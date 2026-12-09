package distributedsystem;

import java.io.*;
import java.net.*;

public class Client
{
    public static void main(String[] args) throws IOException
    {

        // We are assuming that the user will provide the host name and port number as command line arguments
        if (args.length != 3 || (!args[2].equals("A") && !args[2].equals("B")) )
        {
            System.err.println(
                    "Usage: java distributedsystem.Client <host name> <port number> <client id (A or B)>");
            System.exit(1);
        }

        String hostName = args[0];

        // Arbitrary initialization to avoid compilation error, will be set in the try-catch block below
        int portNumber = 0;

        try
        {
            portNumber = Integer.parseInt(args[1]);
        }
        catch (NumberFormatException e)
        {
            System.err.println("Port number must be an integer.");
            System.exit(1);
        }
        try (Socket clientSocket = new Socket(hostName, portNumber))
        {
            PrintWriter idWriter = new PrintWriter(clientSocket.getOutputStream(), true);
            idWriter.println("CLIENT:" + args[2]);

            ClientJobReceiverThread clientJobReceiverThread = new ClientJobReceiverThread(clientSocket);
            ClientListenToServerThread clientListenToServerThread = new ClientListenToServerThread(clientSocket);

            clientJobReceiverThread.start();
            clientListenToServerThread.start();

            clientJobReceiverThread.join();
            clientListenToServerThread.join();
        }
        catch (InterruptedException e)
        {
            throw new RuntimeException(e);
        }
    }
}
