package sac_ctg;

import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;

public class AgenteCAI extends Agent {
    private double latitud;
    private double longitud;

    protected void setup() {
        String nombre = getLocalName().toUpperCase();
        if (nombre.contains("CENTRO")) { this.latitud = 10.4280; this.longitud = -75.5480; }
        else if (nombre.contains("MANGA")) { this.latitud = 10.4120; this.longitud = -75.5350; }
        else { this.latitud = 10.4200; this.longitud = -75.5400; }

        registrarServicio("centro-comando-cai");
        System.out.printf("%s: Online en %s.%n", getLocalName(), MapaCartagena.obtenerNombreZona(latitud, longitud));

        addBehaviour(new CyclicBehaviour() {
            public void action() {
                MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.REQUEST);
                ACLMessage msg = myAgent.receive(mt);

                if (msg != null) {
                    try {
                        String[] datos = msg.getContent().split("#");
                        int prioridadNueva = Integer.parseInt(datos[0]);
                        int prioridadActual = Integer.parseInt(datos[1]);

                        ACLMessage reply = msg.createReply();
                        if (prioridadNueva >= prioridadActual) {
                            reply.setPerformative(ACLMessage.CONFIRM);
                            reply.setContent("AUTORIZADO");
                        } else {
                            reply.setPerformative(ACLMessage.DISCONFIRM);
                            reply.setContent("DENEGADO");
                        }
                        myAgent.send(reply);
                    } catch (Exception e) {}
                } else { block(); }
            }
        });
    }
    private void registrarServicio(String tipo) {
        DFAgentDescription dfd = new DFAgentDescription();
        dfd.setName(getAID());
        ServiceDescription sd = new ServiceDescription();
        sd.setType(tipo); sd.setName(getLocalName());
        dfd.addServices(sd);
        try { DFService.register(this, dfd); } catch (Exception e) {}
    }
}