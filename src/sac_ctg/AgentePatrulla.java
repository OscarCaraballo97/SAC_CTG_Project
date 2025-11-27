package sac_ctg;

import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import java.util.Random;

public class AgentePatrulla extends Agent {
    private double latitud, longitud;
    private String nombreBase;
    private String estado = "LIBRE";
    private int nivelTareaActual = 0;

    private final String[][] BASES_REALES = {
            {"CAI Bocagrande", "10.4035", "-75.5550"},
            {"CAI Manga", "10.4130", "-75.5340"},
            {"CAI Crespo", "10.4420", "-75.5180"},
            {"CAI San Diego (Centro)", "10.4260", "-75.5480"},
            {"CAI Piedra de Bolívar", "10.4080", "-75.5100"},
            {"CAI Ceballos", "10.3950", "-75.5050"},
            {"CAI Pozón", "10.3850", "-75.4850"},
            {"CAI Laguito", "10.3920", "-75.5580"}
    };

    protected void setup() {
        int idx = new Random().nextInt(BASES_REALES.length);
        this.nombreBase = BASES_REALES[idx][0];
        this.latitud = Double.parseDouble(BASES_REALES[idx][1]);
        this.longitud = Double.parseDouble(BASES_REALES[idx][2]);

        if (Math.random() > 0.7) {
            estado = "OCUPADO";
            nivelTareaActual = 1;
        }

        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType("servicio-policia");
        sd.setName("Vigilancia");
        dfd.addServices(sd);
        try { DFService.register(this, dfd); } catch (Exception e) { e.printStackTrace(); }

        System.out.println("[RED TÁCTICA] " + getLocalName() + ": Online en " + nombreBase);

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

                        boolean puedeAtender = false;

                        if (estado.equals("LIBRE")) puedeAtender = true;
                        else if (estado.equals("OCUPADO") && prioridadNueva > nivelTareaActual) puedeAtender = true;

                        if (puedeAtender) {
                            double distancia = Math.sqrt(Math.pow(latitud - targetLat, 2) + Math.pow(longitud - targetLon, 2));
                            int eta = (int) (distancia * 1000);

                            ACLMessage propose = msg.createReply();
                            propose.setPerformative(ACLMessage.PROPOSE);

                            String miUbicacion = String.format("%.4f", latitud).replace(',', '.') + "," + String.format("%.4f", longitud).replace(',', '.');
                            propose.setContent(eta + "#" + miUbicacion + "#" + nombreBase);

                            myAgent.send(propose);
                        }
                    }
                    else if (msg.getPerformative() == ACLMessage.ACCEPT_PROPOSAL) {
                        estado = "OCUPADO";
                        nivelTareaActual = 3;
                    }
                } else {
                    block();
                }
            }
        });
    }
}