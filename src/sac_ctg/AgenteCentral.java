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
import java.util.Random;

public class AgenteCentral extends Agent {

    private String contacto = "MamaDeJuan";

    protected void setup() {
        System.out.println("[SISTEMA] NODO CENTRAL INICIADO: Gestión de Flotas Masivas Activa.");

        addBehaviour(new CyclicBehaviour() {
            public void action() {
                MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.REQUEST);
                ACLMessage msg = myAgent.receive(mt);

                if (msg != null) {
                    String tipoEmergencia = msg.getContent();
                    System.out.println("\n[ALERTA ENTRANTE] >>> Solicitud: " + tipoEmergencia);

                    double incLat = 10.3700 + (10.4500 - 10.3700) * new Random().nextDouble();
                    double incLon = -75.5600 + (-75.4600 - -75.5600) * new Random().nextDouble();

                    // Notificar al familiar (Solo 1 vez en caso de accidente)
                    String zonaEvento = MapaCartagena.obtenerNombreZona(incLat, incLon);
                    if (tipoEmergencia.equals("ACCIDENTE")) {
                        ACLMessage resumen = new ACLMessage(ACLMessage.INFORM);
                        resumen.addReceiver(new AID(contacto, AID.ISLOCALNAME));
                        resumen.setContent("SISTEMA C2: ACCIDENTE DE TRÁNSITO en " + zonaEvento + ". Múltiples unidades en movilización.");
                        myAgent.send(resumen);

                        myAgent.addBehaviour(new CoordinarDespacho("servicio-policia", incLat, incLon, tipoEmergencia, true));
                        myAgent.addBehaviour(new CoordinarDespacho("servicio-medico", incLat, incLon, tipoEmergencia, true));
                        myAgent.addBehaviour(new CoordinarDespacho("servicio-fuego", incLat, incLon, tipoEmergencia, true));
                    } else {
                        String servicio = "servicio-policia";
                        if (tipoEmergencia.equals("SALUD")) servicio = "servicio-medico";
                        else if (tipoEmergencia.equals("INCENDIO")) servicio = "servicio-fuego";
                        myAgent.addBehaviour(new CoordinarDespacho(servicio, incLat, incLon, tipoEmergencia, false));
                    }
                } else { block(); }
            }
        });
    }

    private class CoordinarDespacho extends OneShotBehaviour {
        private String vectorRespuesta;
        private double lat, lon;
        private String tipoIncidente;
        private boolean modoSilencioso;

        public CoordinarDespacho(String servicio, double lat, double lon, String tipo, boolean silencio) {
            this.vectorRespuesta = servicio;
            this.lat = lat;
            this.lon = lon;
            this.tipoIncidente = tipo;
            this.modoSilencioso = silencio;
        }

        public void action() {
            String zonaOperativa = MapaCartagena.obtenerNombreZona(lat, lon);

            try {
                DFAgentDescription template = new DFAgentDescription();
                ServiceDescription sd = new ServiceDescription();
                sd.setType(vectorRespuesta);
                template.addServices(sd);
                DFAgentDescription[] result = DFService.search(myAgent, template);

                if (result.length > 0) {
                    // Log para ver cuántos agentes hay disponibles
                    System.out.println("   [BUSQUEDA] " + vectorRespuesta + ": Se encontraron " + result.length + " unidades disponibles. Iniciando Licitación...");

                    ACLMessage cfp = new ACLMessage(ACLMessage.CFP);
                    for (DFAgentDescription agent : result) cfp.addReceiver(agent.getName());

                    String contenido = tipoIncidente + "#" + String.format("%.4f", lat).replace(',', '.') + "," + String.format("%.4f", lon).replace(',', '.');
                    cfp.setContent(contenido);
                    myAgent.send(cfp);

                    ACLMessage propuestaOptima = null;
                    int etaMinimo = 9999;
                    long inicio = System.currentTimeMillis();

                    // Esperamos ofertas (2 segundos)
                    while(System.currentTimeMillis() - inicio < 2000) {
                        MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.PROPOSE);
                        ACLMessage resp = myAgent.receive(mt);
                        if (resp != null) {
                            int eta = Integer.parseInt(resp.getContent());

                            // --- LÍNEA NUEVA: MUESTRA LA COMPETENCIA EN CONSOLA ---
                            System.out.println("      >> [OFERTA] " + resp.getSender().getLocalName() + " reporta ETA: " + eta + " min.");
                            // ------------------------------------------------------

                            if (eta < etaMinimo) { etaMinimo = eta; propuestaOptima = resp; }
                        }
                    }

                    if (propuestaOptima != null) {
                        String unidadAdjudicada = propuestaOptima.getSender().getLocalName();
                        ACLMessage accept = propuestaOptima.createReply();
                        accept.setPerformative(ACLMessage.ACCEPT_PROPOSAL);
                        accept.setContent("ORDEN DE DESPACHO CONFIRMADA");
                        myAgent.send(accept);

                        if (!modoSilencioso) {
                            ACLMessage info = new ACLMessage(ACLMessage.INFORM);
                            info.addReceiver(new AID(contacto, AID.ISLOCALNAME));
                            info.setContent("SISTEMA C2: Recurso " + unidadAdjudicada + " (" + vectorRespuesta + ") movilizado a " + zonaOperativa);
                            myAgent.send(info);
                        }

                        System.out.println("\n[REPORTE DE OPERACIÓN] :: VECTOR " + vectorRespuesta.toUpperCase());
                        System.out.println("   > UBICACIÓN:   " + zonaOperativa);
                        System.out.println("   > GANADOR:     " + unidadAdjudicada);
                        System.out.println("   > MEJOR ETA:   " + etaMinimo + " min");
                        System.out.println("   > ESTADO:      DESPACHADO / EN RUTA");
                    } else {
                        System.out.println("[ALERTA CRÍTICA] " + vectorRespuesta + ": Ninguna unidad pudo ofertar.");
                    }
                } else {
                    System.out.println("[ERROR SISTEMA] " + vectorRespuesta + ": No hay agentes registrados.");
                }
            } catch (Exception e) { e.printStackTrace(); }
        }
    }
}