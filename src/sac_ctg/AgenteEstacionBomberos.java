package sac_ctg;

import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;

public class AgenteEstacionBomberos extends Agent {
    private double latitud;
    private double longitud;

    protected void setup() {
        String nombre = getLocalName().toUpperCase();

        if (nombre.contains("BOCA")) {
            this.latitud = 10.4050; this.longitud = -75.5550;
        } else {
            this.latitud = 10.3950; this.longitud = -75.5250;
        }

        registrarServicio("estacion-bomberos");

        String zona = MapaCartagena.obtenerNombreZona(latitud, longitud);
        System.out.printf("%s: Base Fija Operativa en %s (GPS: %.4f, %.4f).%n", getLocalName(), zona, latitud, longitud);

        addBehaviour(new CyclicBehaviour() {
            public void action() {

                MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.REQUEST);
                ACLMessage msg = myAgent.receive(mt);

                if (msg != null) {
                    ACLMessage reply = msg.createReply();

                    reply.setPerformative(ACLMessage.CONFIRM);
                    reply.setContent("AUTORIZADO-RECURSOS-DISPONIBLES");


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