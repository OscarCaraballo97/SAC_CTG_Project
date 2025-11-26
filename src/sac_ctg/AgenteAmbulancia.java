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

public class AgenteAmbulancia extends Agent {
    private double latitud, longitud;

    protected void setup() {
        this.latitud = 10.3700 + (10.4500 - 10.3700) * new Random().nextDouble();
        this.longitud = -75.5500 + (-75.4500 - -75.5500) * new Random().nextDouble();

        registrarServicio();
        String zona = MapaCartagena.obtenerNombreZona(latitud, longitud);
        System.out.printf("[RED SALUD] AMBULANCIA %s: Online en %s.%n", getLocalName(), zona);

        addBehaviour(new CyclicBehaviour() {
            public void action() {
                MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.CFP);
                ACLMessage msg = myAgent.receive(mt);

                if (msg != null) {
                    boolean hayCama = consultarHospital();

                    if (hayCama) {
                        try {
                            String[] partes = msg.getContent().split("#");
                            String[] coords = partes[1].split(",");
                            double targetLat = Double.parseDouble(coords[0]);
                            double targetLon = Double.parseDouble(coords[1]);
                            double distKm = Math.sqrt(Math.pow((targetLat - latitud)*111, 2) + Math.pow((targetLon - longitud)*111, 2));
                            int eta = (int) ((distKm / 40.0) * 60) + 2;

                            ACLMessage reply = msg.createReply();
                            reply.setPerformative(ACLMessage.PROPOSE);
                            reply.setContent(String.valueOf(eta));
                            myAgent.send(reply);
                        } catch(Exception e){}
                    } else {
                        System.out.println(myAgent.getLocalName() + ": No oferto. Hospital sin camas.");
                    }
                } else { block(); }
            }
        });
    }

    private boolean consultarHospital() {
        AID idHosp = buscarServicio("centro-hospitalario");
        if(idHosp == null) return true;

        ACLMessage query = new ACLMessage(ACLMessage.QUERY_REF);
        query.addReceiver(idHosp);
        query.setContent("SOLICITUD-CAMA");

        send(query);

        ACLMessage respuesta = blockingReceive(MessageTemplate.MatchSender(idHosp), 2000);
        return respuesta != null && respuesta.getPerformative() == ACLMessage.CONFIRM;
    }

    private AID buscarServicio(String tipo) {
        DFAgentDescription template = new DFAgentDescription();
        ServiceDescription sd = new ServiceDescription();
        sd.setType(tipo); template.addServices(sd);
        try {
            DFAgentDescription[] result = DFService.search(this, template);
            if (result.length > 0) return result[0].getName();
        } catch (Exception e) {}
        return null;
    }

    private void registrarServicio() {
        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType("servicio-medico"); sd.setName("Ambulancia");
        dfd.addServices(sd);
        try { DFService.register(this, dfd); } catch (Exception e) {}
    }
}