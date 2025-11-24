package sac_ctg;

import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;

public class AgenteContacto extends Agent {
    protected void setup() {
        System.out.println("--- CONTACTO (" + getLocalName() + "): Esperando notificaciones. ---");
        addBehaviour(new CyclicBehaviour() {
            public void action() {
                ACLMessage msg = myAgent.receive();
                if (msg != null && msg.getPerformative() == ACLMessage.INFORM) {
                    System.out.println("\n[WHATSAPP] Para: " + getLocalName() + " | MENSAJE: " + msg.getContent() + "\n");
                } else {
                    block();
                }
            }
        });
    }
}