package sac_ctg;

import jade.core.Agent;
import jade.core.AID;
import jade.core.behaviours.CyclicBehaviour;
import jade.core.behaviours.OneShotBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;
import jade.domain.DFService;
import jade.domain.FIPAAgentManagement.DFAgentDescription;
import jade.domain.FIPAAgentManagement.ServiceDescription;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class AgenteCentral extends Agent {

    protected void setup() {
        System.out.println("[SISTEMA] NODO CENTRAL INICIADO.");
        addBehaviour(new CyclicBehaviour() {
            public void action() {
                MessageTemplate mt = MessageTemplate.or(
                        MessageTemplate.MatchPerformative(ACLMessage.REQUEST),
                        MessageTemplate.MatchPerformative(ACLMessage.PROPAGATE)
                );
                ACLMessage msg = myAgent.receive(mt);

                if (msg != null) {
                    if (msg.getPerformative() == ACLMessage.REQUEST) {
                        String contenido = msg.getContent();
                        String[] partes = contenido.split("#");

                        String tipoEmergencia = partes[0];
                        int prioridad = 2;
                        double incLat = 10.4200;
                        double incLon = -75.5500;

                        try {
                            if (partes.length >= 4) {
                                prioridad = Integer.parseInt(partes[1]);
                                incLat = Double.parseDouble(partes[2].replace(",", "."));
                                incLon = Double.parseDouble(partes[3].replace(",", "."));
                            }
                        } catch (Exception e) {}

                        String zonaEvento = MapaCartagena.obtenerNombreZona(incLat, incLon);
                        System.out.println("\n[ALERTA] >>> " + tipoEmergencia + " (Nivel " + prioridad + ") en " + zonaEvento);

                        if (tipoEmergencia.equals("ACCIDENTE")) {
                            myAgent.addBehaviour(new CoordinarDespacho("servicio-policia", incLat, incLon, tipoEmergencia, prioridad));
                            myAgent.addBehaviour(new CoordinarDespacho("servicio-medico", incLat, incLon, tipoEmergencia, prioridad));
                            myAgent.addBehaviour(new CoordinarDespacho("servicio-fuego", incLat, incLon, tipoEmergencia, prioridad));
                        } else {
                            String servicio = "servicio-policia";
                            if (tipoEmergencia.equals("SALUD")) servicio = "servicio-medico";
                            else if (tipoEmergencia.equals("INCENDIO")) servicio = "servicio-fuego";
                            myAgent.addBehaviour(new CoordinarDespacho(servicio, incLat, incLon, tipoEmergencia, prioridad));
                        }
                    }
                } else { block(); }
            }
        });
    }

    private class CoordinarDespacho extends OneShotBehaviour {
        private String vectorRespuesta;
        private double lat, lon;
        private String tipoIncidente;
        private int nivelPrioridad;

        public CoordinarDespacho(String servicio, double lat, double lon, String tipo, int nivel) {
            this.vectorRespuesta = servicio;
            this.lat = lat;
            this.lon = lon;
            this.tipoIncidente = tipo;
            this.nivelPrioridad = nivel;
        }

        public void action() {
            String zonaOperativa = MapaCartagena.obtenerNombreZona(lat, lon);
            try {
                DFAgentDescription template = new DFAgentDescription();
                ServiceDescription sd = new ServiceDescription();
                sd.setType(vectorRespuesta);
                template.addServices(sd);
                DFAgentDescription[] result = DFService.search(myAgent, template);

                ACLMessage informeWeb = new ACLMessage(ACLMessage.INFORM);
                informeWeb.addReceiver(new AID("Interfaz", AID.ISLOCALNAME));

                if (result.length > 0) {
                    ACLMessage cfp = new ACLMessage(ACLMessage.CFP);
                    for (DFAgentDescription agent : result) cfp.addReceiver(agent.getName());

                    String contenido = tipoIncidente + "#" + String.format("%.4f", lat).replace(',', '.') + "," + String.format("%.4f", lon).replace(',', '.') + "#" + nivelPrioridad;
                    cfp.setContent(contenido);
                    myAgent.send(cfp);

                    List<ACLMessage> propuestas = new ArrayList<>();
                    long inicio = System.currentTimeMillis();

                    while(System.currentTimeMillis() - inicio < 2500) {
                        MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.PROPOSE);
                        ACLMessage resp = myAgent.receive(mt);
                        if (resp != null) {
                            propuestas.add(resp);
                        }
                    }

                    if (!propuestas.isEmpty()) {
                        Collections.sort(propuestas, new Comparator<ACLMessage>() {
                            @Override
                            public int compare(ACLMessage m1, ACLMessage m2) {
                                int eta1 = Integer.parseInt(m1.getContent().split("#")[0]);
                                int eta2 = Integer.parseInt(m2.getContent().split("#")[0]);
                                return Integer.compare(eta1, eta2);
                            }
                        });

                        ACLMessage propuestaOptima = propuestas.get(0);

                        String[] datosGanador = propuestaOptima.getContent().split("#");
                        int etaMinimo = Integer.parseInt(datosGanador[0]);
                        String coordsGanador = datosGanador.length > 1 ? datosGanador[1] : "0,0";
                        String nombreRealBase = datosGanador.length > 2 ? datosGanador[2] : "";

                        String unidadAdjudicada = propuestaOptima.getSender().getLocalName();

                        ACLMessage accept = propuestaOptima.createReply();
                        accept.setPerformative(ACLMessage.ACCEPT_PROPOSAL);
                        accept.setContent("ORDEN CONFIRMADA");
                        myAgent.send(accept);

                        for (int i = 1; i < propuestas.size(); i++) {
                            ACLMessage reject = propuestas.get(i).createReply();
                            reject.setPerformative(ACLMessage.REJECT_PROPOSAL);
                            myAgent.send(reject);
                        }

                        String origenMostrar = "";
                        if (!nombreRealBase.isEmpty()) {
                            origenMostrar = nombreRealBase;
                        } else {
                            String[] c = coordsGanador.split(",");
                            origenMostrar = MapaCartagena.obtenerNombreZona(Double.parseDouble(c[0]), Double.parseDouble(c[1]));
                        }

                        String destinoUsuario = zonaOperativa + " (" + String.format("%.4f", lat) + ", " + String.format("%.4f", lon) + ")";
                        String datosParaWeb = vectorRespuesta + "#" + unidadAdjudicada + "#" + etaMinimo + "#" + zonaOperativa + "#" + destinoUsuario + "#" + origenMostrar;

                        informeWeb.setContent(datosParaWeb);
                        myAgent.send(informeWeb);

                        System.out.println("[REPORTE] " + vectorRespuesta.toUpperCase() + " -> " + unidadAdjudicada + " (Origen: " + origenMostrar + ")");

                    } else {
                        String razon = "Todas las unidades ocupadas/lejanas";
                        String datosParaWeb = vectorRespuesta + "#FALLO#0#" + zonaOperativa + "#" + razon;
                        informeWeb.setContent(datosParaWeb);
                        myAgent.send(informeWeb);
                    }
                } else {
                    String datosParaWeb = vectorRespuesta + "#FALLO#0#" + zonaOperativa + "#Sin Personal Online";
                    informeWeb.setContent(datosParaWeb);
                    myAgent.send(informeWeb);
                }
            } catch (Exception e) { e.printStackTrace(); }
        }
    }
}