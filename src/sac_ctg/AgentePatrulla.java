package sac_ctg;

import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.domain.FIPAException;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import java.util.Random;

public class AgentePatrulla extends Agent {
    private double latitud, longitud;

    protected void setup() {
        this.latitud = 10.3700 + (10.4500 - 10.3700) * new Random().nextDouble();
        this.longitud = -75.5500 + (-75.4500 - -75.5500) * new Random().nextDouble();

        // OBTENER BARRIO ACTUAL
        String miZona = MapaCartagena.obtenerNombreZona(this.latitud, this.longitud);

        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType("servicio-policia");
        sd.setName("Unidad-Policial-Tactíca");
        dfd.addServices(sd);
        try { DFService.register(this, dfd); } catch (FIPAException fe) { fe.printStackTrace(); }

        // Ahora imprime su barrio al iniciar
        System.out.printf("[RED TÁCTICA] PATRULLA %s: Online en %s (GPS: %.4f, %.4f)%n", getLocalName(), miZona, latitud, longitud);

        addBehaviour(new CyclicBehaviour() {
            public void action() {
                MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.CFP);
                ACLMessage msg = myAgent.receive(mt);

                if (msg != null) {
                    try {
                        String[] partes = msg.getContent().split("#");
                        String[] coords = partes[1].split(",");
                        double targetLat = Double.parseDouble(coords[0]);
                        double targetLon = Double.parseDouble(coords[1]);

                        double distKm = Math.sqrt(Math.pow((targetLat - latitud)*111, 2) + Math.pow((targetLon - longitud)*111, 2));
                        int eta = (int) ((distKm / 50.0) * 60) + 1;

                        ACLMessage reply = msg.createReply();
                        reply.setPerformative(ACLMessage.PROPOSE);
                        reply.setContent(String.valueOf(eta));
                        myAgent.send(reply);
                    } catch (Exception e) { e.printStackTrace(); }
                } else { block(); }
            }
        });
    }
}