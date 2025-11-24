package sac_ctg;

import jade.core.AID;
import jade.core.Agent;
import jade.lang.acl.ACLMessage;
import java.util.Scanner;

public class AgenteInterfaz extends Agent {

    protected void setup() {
        System.out.println("[TERMINAL] CONSOLA DE OPERADOR SAC-CTG INICIALIZADA.");

        new Thread(() -> {
            Scanner scanner = new Scanner(System.in);
            while (true) {
                System.out.println("\n==============================================");
                System.out.println("   PLATAFORMA INTEGRADA DE EMERGENCIAS v4.6");
                System.out.println("==============================================");
                System.out.println("SELECCIONE PROTOCOLO DE INCIDENTE:");
                System.out.println("[1] CÓDIGO AZUL (Seguridad / Policía)");
                System.out.println("[2] CÓDIGO BLANCO (Salud / Ambulancia)");
                System.out.println("[3] CÓDIGO ROJO (Incendio / Bomberos)");
                System.out.println("[4] CLAVE OMEGA (Accidente Mayor / Multi-Agencia)");
                System.out.println("[5] FINALIZAR SESIÓN");
                System.out.print("INPUT > ");

                String opcion = scanner.nextLine();
                String tipo = "";

                // Aumentamos el tiempo de espera base según la complejidad
                int tiempoEspera = 4000;

                if (opcion.equals("1")) tipo = "SEGURIDAD";
                else if (opcion.equals("2")) tipo = "SALUD";
                else if (opcion.equals("3")) tipo = "INCENDIO";
                else if (opcion.equals("4")) {
                    tipo = "ACCIDENTE";
                    tiempoEspera = 10000; // <--- 10 SEGUNDOS para accidentes (son 3 reportes)
                }
                else if (opcion.equals("5")) System.exit(0);
                else { System.out.println(">> Comando no reconocido."); continue; }

                enviarSolicitud(tipo);

                // Pausa dinámica: Esperamos más si es un accidente para que no se mezcle el texto
                try { Thread.sleep(tiempoEspera); } catch (Exception e) {}

                System.out.println("\n[SISTEMA] CICLO DE DESPACHO FINALIZADO.");
                System.out.println(">> Presione [ENTER] para limpiar buffer y continuar...");
                scanner.nextLine();
            }
        }).start();
    }

    private void enviarSolicitud(String tipo) {
        ACLMessage msg = new ACLMessage(ACLMessage.REQUEST);
        msg.addReceiver(new AID("Central", AID.ISLOCALNAME));
        msg.setContent(tipo);
        send(msg);
        System.out.println(">> Transmitiendo solicitud '" + tipo + "' al Nodo Central...");
    }
}