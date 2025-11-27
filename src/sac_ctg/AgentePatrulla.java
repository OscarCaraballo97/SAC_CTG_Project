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

public class AgentePatrulla extends Agent {

    private class UnidadPolicial {
        String id;
        String base;
        double lat, lon;
        String estado = "LIBRE";
        int nivelTarea = 0;

        public UnidadPolicial(String id, String base, double lat, double lon) {
            this.id = id;
            this.base = base;
            this.lat = lat;
            this.lon = lon;
        }
    }

    private List<UnidadPolicial> flota = new ArrayList<>();

    private final String[][] BASES_REALES = {
            {"CAI Laguito (Bocagrande)", "10.3925", "-75.5585"},
            {"CAI Centro Histórico", "10.4230", "-75.5490"},
            {"Estación Virgen y Turística (Gaviotas)", "10.4080", "-75.4950"},
            {"Estación Caracoles", "10.3950", "-75.5150"},
            {"CAI Blas de Lezo", "10.3920", "-75.5120"},
            {"CAI Socorro", "10.3850", "-75.5100"},
            {"CAI Nelson Mandela", "10.3700", "-75.4900"},
            {"CAI La Cordialidad", "10.3800", "-75.4800"},
            {"CAI Fredonia", "10.3750", "-75.5000"},
            {"CAI San José de Los Campanos", "10.3550", "-75.4750"},
            {"CAI Pasacaballos", "10.3000", "-75.5200"},
            {"CAI Turbaco", "10.3300", "-75.4100"}
    };

    protected void setup() {
        for (int i = 0; i < BASES_REALES.length; i++) {
            String base = BASES_REALES[i][0];
            double lat = Double.parseDouble(BASES_REALES[i][1]);
            double lon = Double.parseDouble(BASES_REALES[i][2]);

            UnidadPolicial u = new UnidadPolicial("Patrulla-" + String.format("%02d", i + 1), base, lat, lon);

            if (Math.random() > 0.8) {
                u.estado = "OCUPADO";
                u.nivelTarea = 1;
            }
            flota.add(u);
        }

        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType("servicio-policia");
        sd.setName("Central-Vigilancia");
        dfd.addServices(sd);
        try { DFService.register(this, dfd); } catch (Exception e) { e.printStackTrace(); }

        System.out.println("[RED TÁCTICA] Central de Patrullas: Online. Controlando " + flota.size() + " unidades en Cartagena y alrededores.");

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

                        UnidadPolicial mejorUnidad = null;
                        int mejorETA = Integer.MAX_VALUE;

                        for (UnidadPolicial u : flota) {
                            boolean disponible = false;
                            if (u.estado.equals("LIBRE")) disponible = true;
                            else if (u.estado.equals("OCUPADO") && prioridadNueva > u.nivelTarea) disponible = true;

                            if (disponible) {
                                double dist = Math.sqrt(Math.pow(u.lat - targetLat, 2) + Math.pow(u.lon - targetLon, 2));
                                int eta = (int) (dist * 1000);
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
                            for (UnidadPolicial u : flota) {
                                if (u.id.equals(idAsignada)) {
                                    u.estado = "OCUPADO";
                                    u.nivelTarea = 3;
                                    System.out.println(">> [DESPACHO] " + u.id + " asignada y saliendo de " + u.base);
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