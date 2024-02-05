package Server;

//Port range: 26900-26909

import Shared.MessageHandler;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;

public class ServerMain {
    static final int port = 26900;

    public static void main(String[] args) {

        try {
            ServerSocket serverSocket = new ServerSocket(port);
            System.out.println("Receiving connections on port " + port);

            for(;;) {
                Socket socket = serverSocket.accept();
                System.out.println("Got connection on " + socket);

                ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
                ObjectInputStream in = new ObjectInputStream(socket.getInputStream());

                //Receive encoded longs
                long[] receivedLongs = (long[]) in.readObject();

                //Decode received longs
                long[] decodedLongs = MessageHandler.xorMessageList(receivedLongs);

                //Validate
                long[] validationLongs = MessageHandler.generateLongs(receivedLongs.length);
                boolean allIsWell = true;
                for(int i = 0; i < validationLongs.length; i++) {
                    if(validationLongs[i] != decodedLongs[i]) {
                        allIsWell = false;
                        System.out.println("Mismatch.");
                    }
                }

                if(allIsWell) System.out.println("All is well.");

                //Rotate key
                MessageHandler.xorShift();

                //Encode
                long[] longsToSendBack = MessageHandler.xorMessageList(decodedLongs);

                //Send them back
                out.writeObject(longsToSendBack);
                out.flush();


                System.out.println("-------------------");
            }
        } catch (IOException e) {

            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(-1);

        } catch (ClassNotFoundException e) {

            System.err.println("Class not found.");
            e.printStackTrace();
            System.exit(1);

        }
    }
}
