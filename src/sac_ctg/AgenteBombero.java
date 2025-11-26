package sac_ctg;

import jade.core.Agent;
import jade.core.AID;
import jade.core.behaviours.CyclicBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.domain.FIPAException;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import java.util.Random;

public class AgenteBombero extends Agent {
    private double latitud, longitud;

    protected void setup() {
        this.latitud = 10.3800 + (10.4400 - 10.3800) * new Random().nextDouble();
        this.longitud = -75.5500 + (-75.4900 - -75.5500) * new Random().nextDouble();

        String miZona = MapaCartagena.obtenerNombreZona(this.latitud, this.longitud);

        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType("servicio-fuego");
        sd.setName("Unidad-Bomberos-CTG");
        dfd.addServices(sd);
        try { DFService.register(this, dfd); } catch (FIPAException fe) { fe.printStackTrace(); }

        System.out.printf("[RED FUEGO] BOMBERO %s: Online en %s.%n", getLocalName(), miZona);

        addBehaviour(new CyclicBehaviour() {
            public void action() {
                MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.CFP);
                ACLMessage msg = myAgent.receive(mt);

                if (msg != null) {
                    boolean autorizado = consultarEstacion();

                    if (autorizado) {
                        try {
                            String[] partes = msg.getContent().split("#");
                            String[] coords = partes[1].split(",");
                            double targetLat = Double.parseDouble(coords[0]);
                            double targetLon = Double.parseDouble(coords[1]);

                            double distKm = Math.sqrt(Math.pow((targetLat - latitud)*111, 2) + Math.pow((targetLon - longitud)*111, 2));

                            int eta = (int) ((distKm / 35.0) * 60) + 3;

                            ACLMessage reply = msg.createReply();
                            reply.setPerformative(ACLMessage.PROPOSE);
                            reply.setContent(String.valueOf(eta));
                            myAgent.send(reply);

                        } catch (Exception e) { e.printStackTrace(); }
                    }
                } else { block(); }
            }
        });
    }

    private boolean consultarEstacion() {
        AID idEstacion = buscarServicio("estacion-bomberos");
        if(idEstacion == null) return true; // Si no hay estación, opera autónomo

        ACLMessage request = new ACLMessage(ACLMessage.REQUEST);
        request.addReceiver(idEstacion);
        request.setContent("SOLICITUD-RECURSOS-AGUA");

        send(request);

        ACLMessage respuesta = blockingReceive(MessageTemplate.MatchSender(idEstacion), 2000);
        return respuesta != null && respuesta.getPerformative() == ACLMessage.CONFIRM;
    }

    private AID buscarServicio(String tipo) {
        DFAgentDescription template = new DFAgentDescription();
        ServiceDescription sd = new ServiceDescription();
        sd.setType(tipo);
        template.addServices(sd);
        try {
            DFAgentDescription[] result = DFService.search(this, template);
            if (result.length > 0) return result[0].getName();
        } catch (Exception e) {}
        return null;
    }
}