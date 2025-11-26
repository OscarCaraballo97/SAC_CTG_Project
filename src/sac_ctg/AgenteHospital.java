package sac_ctg;

import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import java.util.Random;

public class AgenteHospital extends Agent {
    private int camasDisponibles;
    private double latitud, longitud;

    protected void setup() {
        this.camasDisponibles = new Random().nextInt(8) + 1;


        this.latitud = 10.4020; this.longitud = -75.5560;

        registrarServicio("centro-hospitalario");
        System.out.printf("%s: Online. Camas: %d%n", getLocalName(), camasDisponibles);

        addBehaviour(new CyclicBehaviour() {
            public void action() {
                MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.QUERY_REF);
                ACLMessage msg = myAgent.receive(mt);

                if (msg != null) {
                    ACLMessage reply = msg.createReply();
                    if (camasDisponibles > 0) {
                        camasDisponibles--;
                        reply.setPerformative(ACLMessage.CONFIRM);
                        reply.setContent("AUTORIZADO");
                    } else {
                        reply.setPerformative(ACLMessage.DISCONFIRM);
                        reply.setContent("RECHAZADO");
                    }
                    myAgent.send(reply);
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