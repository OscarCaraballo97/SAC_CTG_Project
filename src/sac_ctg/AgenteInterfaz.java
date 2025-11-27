package sac_ctg;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import jade.core.AID;
import jade.core.Agent;
import jade.core.behaviours.CyclicBehaviour;
import jade.lang.acl.ACLMessage;
import jade.lang.acl.MessageTemplate;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AgenteInterfaz extends Agent {

    private volatile String estadoActual = "ESPERANDO";
    private volatile List<String> listaResultados = new ArrayList<>();

    protected void setup() {
        System.out.println("[INTERFAZ WEB] Servidor listo en http://localhost:8080");
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
            server.createContext("/", new PaginaWebHandler());
            server.createContext("/api/alerta", new AlertaHandler());
            server.createContext("/api/estado", new EstadoHandler());
            server.createContext("/api/cancelar", new CancelarHandler());
            server.setExecutor(null);
            server.start();
            try { java.awt.Desktop.getDesktop().browse(new URI("http://localhost:8080")); } catch (Exception e) {}
        } catch (Exception e) { e.printStackTrace(); }

        addBehaviour(new CyclicBehaviour() {
            public void action() {
                MessageTemplate mt = MessageTemplate.MatchPerformative(ACLMessage.INFORM);
                ACLMessage msg = myAgent.receive(mt);

                if (msg != null) {
                    String contenido = msg.getContent();
                    if(contenido.contains("#")) {
                        String[] partes = contenido.split("#");

                        String tipo = partes[0].trim();
                        String ganador = partes[1].replace("\"", "").trim();
                        String tiempo = partes[2].trim();
                        String ubicacion = partes[3].replace("\"", "").trim();
                        String destino = partes[4].replace("\"", "").trim();
                        String origen = (partes.length > 5) ? partes[5].replace("\"", "").trim() : "Desconocido";

                        String estado = "EXITO";
                        if (ganador.equals("FALLO")) estado = "FALLO";

                        String jsonItem = String.format(
                                "{\"tipo\":\"%s\", \"estado\":\"%s\", \"ganador\":\"%s\", \"tiempo\":\"%s\", \"ubicacion\":\"%s\", \"destino\":\"%s\", \"origen\":\"%s\"}",
                                tipo, estado, ganador, tiempo, ubicacion, destino, origen
                        );

                        synchronized (listaResultados) { listaResultados.add(jsonItem); }
                        estadoActual = "FINALIZADO";
                    }
                } else { block(); }
            }
        });
    }

    class PaginaWebHandler implements HttpHandler {
        public void handle(HttpExchange t) throws IOException {
            String ruta = System.getProperty("user.dir") + "/src/sac_ctg/index.html";
            byte[] response = Files.readAllBytes(Paths.get(ruta));
            t.sendResponseHeaders(200, response.length);
            OutputStream os = t.getResponseBody();
            os.write(response);
            os.close();
        }
    }

    class AlertaHandler implements HttpHandler {
        public void handle(HttpExchange t) throws IOException {
            String query = t.getRequestURI().getQuery();
            Map<String, String> params = queryToMap(query);

            String tipoJADE = "SEGURIDAD";
            String tipoWeb = params.getOrDefault("tipo", "policia");
            if(tipoWeb.equals("ambulancia")) tipoJADE = "SALUD";
            else if(tipoWeb.equals("bomberos")) tipoJADE = "INCENDIO";
            else if(tipoWeb.equals("incidente_mayor")) tipoJADE = "ACCIDENTE";

            String nivelWeb = params.getOrDefault("nivel", "Normal");
            int prioridad = nivelWeb.equalsIgnoreCase("Critico") ? 3 : (nivelWeb.equalsIgnoreCase("Leve") ? 1 : 2);

            String lat = params.getOrDefault("lat", "10.4000").replace(",", ".");
            String lon = params.getOrDefault("lon", "-75.5000").replace(",", ".");

            System.out.println("[WEB] Solicitud: " + tipoJADE + " | Nivel: " + prioridad);

            synchronized (listaResultados) { listaResultados.clear(); }
            estadoActual = "PROCESANDO";

            ACLMessage msg = new ACLMessage(ACLMessage.REQUEST);
            msg.addReceiver(new AID("Central", AID.ISLOCALNAME));
            msg.setContent(tipoJADE + "#" + prioridad + "#" + lat + "#" + lon);
            send(msg);

            String response = "OK";
            t.sendResponseHeaders(200, response.length());
            OutputStream os = t.getResponseBody();
            os.write(response.getBytes());
            os.close();
        }
        private Map<String, String> queryToMap(String query) {
            Map<String, String> result = new HashMap<>();
            if (query == null) return result;
            for (String param : query.split("&")) {
                String[] entry = param.split("=");
                if (entry.length > 1) result.put(entry[0], entry[1]);
            }
            return result;
        }
    }

    class EstadoHandler implements HttpHandler {
        public void handle(HttpExchange t) throws IOException {
            StringBuilder jsonBuilder = new StringBuilder("[");
            synchronized (listaResultados) {
                for (int i = 0; i < listaResultados.size(); i++) {
                    jsonBuilder.append(listaResultados.get(i));
                    if (i < listaResultados.size() - 1) jsonBuilder.append(",");
                }
            }
            jsonBuilder.append("]");
            String jsonResponse = String.format("{\"status\":\"%s\", \"data\":%s}", estadoActual, jsonBuilder.toString());
            t.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
            byte[] responseBytes = jsonResponse.getBytes(StandardCharsets.UTF_8);
            t.sendResponseHeaders(200, 0);
            OutputStream os = t.getResponseBody();
            os.write(responseBytes);
            os.close();
        }
    }

    class CancelarHandler implements HttpHandler {
        public void handle(HttpExchange t) throws IOException {
            estadoActual = "ESPERANDO";
            synchronized (listaResultados) { listaResultados.clear(); }
            String response = "OK";
            t.sendResponseHeaders(200, 0);
            OutputStream os = t.getResponseBody();
            os.write(response.getBytes());
            os.close();
        }
    }
}