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
            {"Hospital Canapote", "10.4380", "-75.5250"},
            {"C.S. Esperanza (Plaza Navidad)", "10.4450", "-75.5100"},
            {"C.S. La Boquilla", "10.4700", "-75.5000"},
            {"C.S. Candelaria (Alcibia)", "10.4150", "-75.5050"},
            {"C.S. Blas de Lezo", "10.3920", "-75.5120"},
            {"C.S. Nelson Mandela", "10.3700", "-75.4900"},
            {"C.S. Nuevo Paraíso", "10.3900", "-75.4850"},
            {"C.S. Olaya Herrera", "10.4000", "-75.4900"},
            {"C.S. Pasacaballos", "10.3000", "-75.5200"},
            {"Hospital Salud Pozón", "10.3850", "-75.4700"},
            {"Hospital Arroz Barato (Mamonal)", "10.3400", "-75.5000"},
            {"Hosp. Universitario del Caribe", "10.4085", "-75.5150"},
            {"Clínica Cartagena del Mar", "10.4180", "-75.5350"},
            {"Gestión Salud (San Fernando)", "10.3800", "-75.5000"},
            {"Clínica San José de Torices", "10.4350", "-75.5250"},
            {"Mega Urgencias Blas de Lezo", "10.3950", "-75.5150"}
    };

    protected void setup() {
        for (int i = 0; i < BASES_REALES.length; i++) {
            String base = BASES_REALES[i][0];
            double lat = Double.parseDouble(BASES_REALES[i][1]);
            double lon = Double.parseDouble(BASES_REALES[i][2]);

            UnidadMedica u = new UnidadMedica("Ambulancia-" + String.format("%02d", i + 1), base, lat, lon);

            if (Math.random() > 0.7) {
                u.estado = "OCUPADO";
                u.nivelTarea = 1;
            }
            flota.add(u);
        }

        // REGISTRO DEL AGENTE DESPACHADOR
        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType("servicio-medico");
        sd.setName("Central-Medica");
        dfd.addServices(sd);
        try { DFService.register(this, dfd); } catch (Exception e) { e.printStackTrace(); }

        System.out.println("[RED SALUD] Central Médica: Online. Controlando " + flota.size() + " ambulancias en la red hospitalaria.");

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
                        String[] coords = content[1].split(",");
                        double targetLat = Double.parseDouble(coords[0]);
                        double targetLon = Double.parseDouble(coords[1]);
                        int prioridadNueva = Integer.parseInt(content[2]);

                        // BUSCAR LA MEJOR UNIDAD DE LA FLOTA
                        UnidadMedica mejorUnidad = null;
                        int mejorETA = Integer.MAX_VALUE;

                        for (UnidadMedica u : flota) {
                            boolean disponible = false;
                            if (u.estado.equals("LIBRE")) disponible = true;
                                // Regla de prioridad: Liberar si la nueva es más grave
                            else if (u.estado.equals("OCUPADO") && prioridadNueva > u.nivelTarea) disponible = true;

                            if (disponible) {
                                double dist = Math.sqrt(Math.pow(u.lat - targetLat, 2) + Math.pow(u.lon - targetLon, 2));
                                int eta = (int) (dist * 1200); // Velocidad Ambulancia
                                if (eta < mejorETA) {
                                    mejorETA = eta;
                                    mejorUnidad = u;
                                }
                            }
                        }

                        if (mejorUnidad != null) {
                            ACLMessage propose = msg.createReply();
                            propose.setPerformative(ACLMessage.PROPOSE);

                            String ubicacion = String.format("%.4f", mejorUnidad.lat).replace(',', '.') + "," + String.format("%.4f", mejorUnidad.lon).replace(',', '.');

                            // Enviamos: ETA # UBICACION # BASE # ID_UNIDAD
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
                                    System.out.println(">> [DESPACHO SALUD] " + u.id + " despachada de urgencia desde " + u.base);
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