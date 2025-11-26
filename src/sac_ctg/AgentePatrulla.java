package sac_ctg;

import jade.core.Agent;
import jade.core.AID;
import jade.core.behaviours.CyclicBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import java.util.Random;

public class AgentePatrulla extends Agent {
    private double latitud, longitud;
    private int prioridadActual = 0;

    protected void setup() {
        this.latitud = 10.3700 + (10.4500 - 10.3700) * new Random().nextDouble();
        this.longitud = -75.5500 + (-75.4500 - -75.5500) * new Random().nextDouble();

        if(new Random().nextBoolean()) prioridadActual = 1;

        registrarServicio();
        String zona = MapaCartagena.obtenerNombreZona(latitud, longitud);
        String estado = prioridadActual == 0 ? "LIBRE" : "EN VIGILANCIA (Nivel 1)";
        System.out.printf("[RED TÁCTICA] PATRULLA %s: Online en %s. Estado: %s%n", getLocalName(), zona, estado);

        addBehaviour(new CyclicBehaviour() {
            public void action() {
                MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.CFP);
                ACLMessage msg = myAgent.receive(mt);

                if (msg != null) {
                    try {
                        String[] partes = msg.getContent().split("#");
                        String tipoEmergencia = partes[0];

                        int prioridadNueva = 2;
                        if (tipoEmergencia.equals("ACCIDENTE")) prioridadNueva = 3;

                        // Llamada a función auxiliar
                        boolean autorizado = consultarCAI(prioridadNueva);

                        if (autorizado) {
                            String[] coords = partes[1].split(",");
                            double targetLat = Double.parseDouble(coords[0]);
                            double targetLon = Double.parseDouble(coords[1]);
                            double distKm = Math.sqrt(Math.pow((targetLat - latitud)*111, 2) + Math.pow((targetLon - longitud)*111, 2));
                            int eta = (int) ((distKm / 50.0) * 60) + 1;

                            ACLMessage reply = msg.createReply();
                            reply.setPerformative(ACLMessage.PROPOSE);
                            reply.setContent(String.valueOf(eta));
                            myAgent.send(reply);

                            prioridadActual = prioridadNueva;
                        }
                    } catch (Exception e) { e.printStackTrace(); }
                } else { block(); }
            }
        });
    }

    private boolean consultarCAI(int prioridadNueva) {
        AID idCAI = buscarServicio("centro-comando-cai");
        if(idCAI == null) return true;

        ACLMessage request = new ACLMessage(ACLMessage.REQUEST);
        request.addReceiver(idCAI);
        request.setContent(prioridadNueva + "#" + prioridadActual);

        send(request);

        ACLMessage respuesta = blockingReceive(MessageTemplate.MatchSender(idCAI), 2000);
        return respuesta != null && respuesta.getPerformative() == ACLMessage.CONFIRM;
    }

    private AID buscarServicio(String tipo) {
        DFAgentDescription template = new DFAgentDescription();
        ServiceDescription sd = new ServiceDescription();
        sd.setType(tipo); template.addServices(sd);
        try {
            DFAgentDescription[] result = DFService.search(this, template); // Usar this
            if (result.length > 0) return result[0].getName();
        } catch (Exception e) {}
        return null;
    }

    private void registrarServicio() {
        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType("servicio-policia"); sd.setName("Policia");
        dfd.addServices(sd);
        try { DFService.register(this, dfd); } catch (Exception e) {}
    }
}