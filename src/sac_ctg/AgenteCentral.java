package sac_ctg;

import jade.core.Agent;
import jade.core.AID;
import jade.core.behaviours.TickerBehaviour;
import jade.core.behaviours.OneShotBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;

public class AgenteCentral extends Agent {
    // Definimos a quién vamos a llamar (Nombres locales)
    private String[] patrullas = {"PatrullaNorte", "PatrullaSur", "PatrullaCentro"};
    private String contacto = "MamaDeJuan";

    protected void setup() {
        System.out.println("CENTRAL 123 (SAC-CTG): Iniciada.");
        // Simulamos una alerta cada 15 segundos
        addBehaviour(new TickerBehaviour(this, 15000) {
            protected void onTick() {
                System.out.println("\n=== ¡ALERTA! REPORTE DE ROBO ===");
                myAgent.addBehaviour(new Subasta());
            }
        });
    }

    private class Subasta extends OneShotBehaviour {
        public void action() {
            // 1. Enviar CFP
            ACLMessage cfp = new ACLMessage(ACLMessage.CFP);
            for (String p : patrullas) {
                cfp.addReceiver(new AID(p, AID.ISLOCALNAME));
            }
            cfp.setContent("ROBO en Torre del Reloj");
            myAgent.send(cfp);
            System.out.println("CENTRAL: Subasta iniciada (CFP enviado)...");

            // 2. Esperar respuestas (Simulado con espera simple)
            ACLMessage mejorOferta = null;
            int mejorTiempo = 999;
            long inicio = System.currentTimeMillis();

            // Damos 2 segundos para recibir ofertas
            while(System.currentTimeMillis() - inicio < 2000) {
                MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.PROPOSE);
                ACLMessage msg = myAgent.receive(mt);
                if (msg != null) {
                    int tiempo = Integer.parseInt(msg.getContent());
                    System.out.println("CENTRAL: Oferta de " + msg.getSender().getLocalName() + ": " + tiempo + " min.");
                    if (tiempo < mejorTiempo) {
                        mejorTiempo = tiempo;
                        mejorOferta = msg;
                    }
                }
            }

            // 3. Adjudicar
            if (mejorOferta != null) {
                System.out.println("CENTRAL: >>> ASIGNANDO A " + mejorOferta.getSender().getLocalName() + " <<<");
                // Notificar Contacto
                ACLMessage info = new ACLMessage(ACLMessage.INFORM);
                info.addReceiver(new AID(contacto, AID.ISLOCALNAME));
                info.setContent("Tu familiar reportó ROBO. Ayuda en camino (" + mejorOferta.getSender().getLocalName() + ")");
                myAgent.send(info);
            } else {
                System.out.println("CENTRAL: No hay unidades disponibles.");
            }
        }
    }
}