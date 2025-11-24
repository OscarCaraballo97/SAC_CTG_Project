package sac_ctg;

import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import java.util.Random;

public class AgentePatrulla extends Agent {
    protected void setup() {
        System.out.println(">>> PATRULLA " + getLocalName() + ": En servicio.");
        addBehaviour(new CyclicBehaviour() {
            public void action() {
                MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.CFP);
                ACLMessage msg = myAgent.receive(mt);
                if (msg != null) {
                    System.out.println(">>> " + getLocalName() + ": Recibí alerta. Calculando...");
                    int tiempo = new Random().nextInt(15) + 1;
                    ACLMessage reply = msg.createReply();
                    reply.setPerformative(ACLMessage.PROPOSE);
                    reply.setContent(String.valueOf(tiempo));
                    System.out.println(">>> " + getLocalName() + ": Ofertando " + tiempo + " min.");
                    myAgent.send(reply);
                } else {
                    block();
                }
            }
        });
    }
}