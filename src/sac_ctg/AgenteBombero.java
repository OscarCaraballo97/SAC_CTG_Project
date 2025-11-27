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
        for (int i = 1; i <= 10; i++) {
            int baseIdx = (i - 1) % BASES_REALES.length;
            String base = BASES_REALES[baseIdx][0];
            double lat = Double.parseDouble(BASES_REALES[baseIdx][1]);
            double lon = Double.parseDouble(BASES_REALES[baseIdx][2]);

            UnidadBomberos u = new UnidadBomberos("Maquina-" + String.format("%02d", i), base, lat, lon);
            if (Math.random() > 0.8) { u.estado = "OCUPADO"; u.nivelTarea = 2; }
            flota.add(u);
        }

        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType("servicio-fuego");
        sd.setName("Cuerpo-Bomberos");
        dfd.addServices(sd);
        try { DFService.register(this, dfd); } catch (Exception e) { e.printStackTrace(); }

        System.out.println("[RED FUEGO] Estación Central: Online. Controlando " + flota.size() + " máquinas.");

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

                        UnidadBomberos mejorUnidad = null;
                        int mejorETA = Integer.MAX_VALUE;

                        for (UnidadBomberos u : flota) {
                            boolean disponible = false;
                            if (u.estado.equals("LIBRE")) disponible = true;
                            else if (u.estado.equals("OCUPADO") && prioridadNueva > u.nivelTarea) disponible = true;

                            if (disponible) {
                                double dist = Math.sqrt(Math.pow(u.lat - targetLat, 2) + Math.pow(u.lon - targetLon, 2));
                                int eta = (int) (dist * 1500);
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
                                    System.out.println(">> [DESPACHO] " + u.id + " activada desde " + u.base);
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