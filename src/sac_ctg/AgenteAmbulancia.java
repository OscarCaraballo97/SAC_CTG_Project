package sac_ctg;

import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import java.util.ArrayList;
import java.util.List;

public class AgenteAmbulancia extends Agent {

    private class UnidadMedica {
        String id;
        String base;
        double lat, lon;
        String estado = "LIBRE";
        int nivelTarea = 0;

        public UnidadMedica(String id, String base, double lat, double lon) {
            this.id = id;
            this.base = base;
            this.lat = lat;
            this.lon = lon;
        }
    }

    private List<UnidadMedica> flota = new ArrayList<>();

    private final String[][] BASES_REALES = {
            {"Hosp. Canapote", "10.4380", "-75.5250"},
            {"C.S. Esperanza", "10.4450", "-75.5100"},
            {"C.S. La Boquilla", "10.4700", "-75.5000"},
            {"C.S. Candelaria", "10.4150", "-75.5050"},
            {"C.S. Blas de Lezo", "10.3920", "-75.5120"},
            {"C.S. Nelson Mandela", "10.3700", "-75.4900"},
            {"C.S. Nuevo Paraíso", "10.3900", "-75.4850"},
            {"C.S. Olaya Herrera", "10.4000", "-75.4900"},
            {"C.S. Pasacaballos", "10.3000", "-75.5200"},
            {"Hosp. Salud Pozón", "10.3850", "-75.4700"},
            {"Hosp. Arroz Barato", "10.3400", "-75.5000"},
            {"Maternidad Rafael Calvo", "10.4100", "-75.5200"},
            {"Hosp. Universitario", "10.4085", "-75.5150"},
            {"Clínica Cartagena Mar", "10.4180", "-75.5350"},
            {"Gestión Salud", "10.3800", "-75.5000"},
            {"Clínica Torices", "10.4350", "-75.5250"},
            {"Urgencias Blas Lezo", "10.3950", "-75.5150"}
    };

    protected void setup() {
        for (int i = 0; i < BASES_REALES.length; i++) {
            UnidadMedica u = new UnidadMedica("Ambulancia-" + String.format("%02d", i + 1), BASES_REALES[i][0], Double.parseDouble(BASES_REALES[i][1]), Double.parseDouble(BASES_REALES[i][2]));
            if (Math.random() > 0.7) { u.estado = "OCUPADO"; u.nivelTarea = 1; }
            flota.add(u);
        }

        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType("servicio-medico");
        sd.setName("Central-Medica");
        dfd.addServices(sd);
        try { DFService.register(this, dfd); } catch (Exception e) { e.printStackTrace(); }

        System.out.println("[RED SALUD] Central Médica Online (" + flota.size() + " ambulancias).");

        addBehaviour(new CyclicBehaviour() {
            public void action() {
                MessageTemplate mt = MessageTemplate.or(
                        MessageTemplate.MatchPerformative(ACLMessage.CFP),
                        MessageTemplate.MatchPerformative(ACLMessage.ACCEPT_PROPOSAL)
                );
                ACLMessage msg = myAgent.receive(mt);

                if (msg != null) {
                    if (msg.getPerformative() == ACLMessage.CFP) {
                        String[] content = msg.getContent().split("#");
                        double targetLat = Double.parseDouble(content[1].split(",")[0]);
                        double targetLon = Double.parseDouble(content[1].split(",")[1]);
                        int prioridadEmergencia = Integer.parseInt(content[2]);

                        System.out.println("\n--- 🚑 SIMULACIÓN DE LICITACIÓN (SALUD) ---");
                        System.out.println("Emergencia Nivel " + prioridadEmergencia + ". Buscando ambulancia más cercana...");

                        UnidadMedica mejorUnidad = null;
                        int mejorETA = Integer.MAX_VALUE;

                        for (UnidadMedica u : flota) {
                            double dist = Math.sqrt(Math.pow(u.lat - targetLat, 2) + Math.pow(u.lon - targetLon, 2)) * 111;
                            int eta = (int) (dist * 4);

                            String decision = "DESCARTADO";
                            boolean esCandidato = false;

                            if (u.estado.equals("LIBRE")) {
                                decision = "CANDIDATO";
                                esCandidato = true;
                            } else {
                                if (prioridadEmergencia >= 3 && u.nivelTarea < 3) {
                                    decision = "LIBERAR (Urgencia Vital)";
                                    esCandidato = true;
                                } else {
                                    decision = "OCUPADO (No disponible)";
                                }
                            }

                            System.out.printf("   > %-14s | %-20s | Dist: %4.1f km | %s\n", u.id, u.base, dist, decision);

                            if (esCandidato) {
                                if (eta < mejorETA) {
                                    mejorETA = eta;
                                    mejorUnidad = u;
                                }
                            }
                        }

                        if (mejorUnidad != null) {
                            System.out.println("   >>> GANADOR: " + mejorUnidad.id + " (" + mejorUnidad.base + ")\n");
                            ACLMessage propose = msg.createReply();
                            propose.setPerformative(ACLMessage.PROPOSE);
                            String ubicacion = String.format("%.4f", mejorUnidad.lat).replace(',', '.') + "," + String.format("%.4f", mejorUnidad.lon).replace(',', '.');
                            propose.setContent(mejorETA + "#" + ubicacion + "#" + mejorUnidad.base + "#" + mejorUnidad.id);
                            myAgent.send(propose);
                        }
                    }
                    else if (msg.getPerformative() == ACLMessage.ACCEPT_PROPOSAL) {
                        String contenido = msg.getContent();
                        if (contenido.startsWith("CONFIRMADO#")) {
                            String idAsignada = contenido.split("#")[1];
                            for (UnidadMedica u : flota) {
                                if (u.id.equals(idAsignada)) {
                                    u.estado = "OCUPADO";
                                    u.nivelTarea = 3;
                                    System.out.println(">> [DESPACHO SALUD] " + u.id + " despachada.");
                                    break;
                                }
                            }
                        }
                    }
                } else { block(); }
            }
        });
    }
}