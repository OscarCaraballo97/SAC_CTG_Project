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

public class AgenteBombero extends Agent {

    private class UnidadBomberos {
        String id;
        String base;
        double lat, lon;
        String estado = "LIBRE";
        int nivelTarea = 0;

        public UnidadBomberos(String id, String base, double lat, double lon) {
            this.id = id;
            this.base = base;
            this.lat = lat;
            this.lon = lon;
        }
    }

    private List<UnidadBomberos> flota = new ArrayList<>();

    private final String[][] BASES_REALES = {
            {"Estación Santa Lucía", "10.4050", "-75.5250"},
            {"Estación Bocagrande", "10.4010", "-75.5560"},
            {"Estación Bosque", "10.3850", "-75.5200"}
    };

    protected void setup() {
        int contador = 1;
        for (int i = 0; i < BASES_REALES.length; i++) {
            for(int j=0; j<2; j++) {
                UnidadBomberos u = new UnidadBomberos("Maquina-" + String.format("%02d", contador++), BASES_REALES[i][0], Double.parseDouble(BASES_REALES[i][1]), Double.parseDouble(BASES_REALES[i][2]));
                if (Math.random() > 0.8) { u.estado = "OCUPADO"; u.nivelTarea = 2; }
                flota.add(u);
            }
        }

        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType("servicio-fuego");
        sd.setName("Cuerpo-Bomberos");
        dfd.addServices(sd);
        try { DFService.register(this, dfd); } catch (Exception e) { e.printStackTrace(); }

        System.out.println("[RED FUEGO] Central de Bomberos Online (" + flota.size() + " máquinas).");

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

                        System.out.println("\n--- 🔥 SIMULACIÓN DE LICITACIÓN (BOMBEROS) ---");

                        UnidadBomberos mejorUnidad = null;
                        int mejorETA = Integer.MAX_VALUE;

                        for (UnidadBomberos u : flota) {
                            double dist = Math.sqrt(Math.pow(u.lat - targetLat, 2) + Math.pow(u.lon - targetLon, 2)) * 111;
                            int eta = (int) (dist * 5);

                            String decision = "DESCARTADO";
                            boolean esCandidato = false;

                            if (u.estado.equals("LIBRE")) {
                                decision = "CANDIDATO";
                                esCandidato = true;
                            } else {
                                if (prioridadEmergencia >= 3 && u.nivelTarea < 3) {
                                    decision = "LIBERAR (Incendio Mayor)";
                                    esCandidato = true;
                                } else {
                                    decision = "OCUPADO";
                                }
                            }

                            System.out.printf("   > %-10s | %-20s | Dist: %4.1f km | %s\n", u.id, u.base, dist, decision);

                            if (esCandidato) {
                                if (eta < mejorETA) {
                                    mejorETA = eta;
                                    mejorUnidad = u;
                                }
                            }
                        }

                        if (mejorUnidad != null) {
                            System.out.println("   >>> GANADOR: " + mejorUnidad.id + "\n");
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
                            for (UnidadBomberos u : flota) {
                                if (u.id.equals(idAsignada)) {
                                    u.estado = "OCUPADO";
                                    u.nivelTarea = 3;
                                    System.out.println(">> [DESPACHO] " + u.id + " activada.");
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