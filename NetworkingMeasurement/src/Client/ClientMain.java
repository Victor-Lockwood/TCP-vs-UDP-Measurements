package Client;

import Shared.MessageHandler;

import java.io.*;
import java.net.Socket;
import java.net.UnknownHostException;

//Port range: 26900-26909
public class ClientMain {
    public static void main(String[] args) {
        String host = "127.0.0.1";
        int port = 26900;

        Socket socket = null;
        ObjectOutputStream out = null;
        ObjectInputStream in = null;

        try {
            for(int i = 0; i < 2; i++) {
                socket = new Socket(host, port);
                out = new ObjectOutputStream(socket.getOutputStream());
                in = new ObjectInputStream(socket.getInputStream());

                //Generate our longs
                long[] longsToSend = MessageHandler.generateLongs(8);
                //Encode them
                long[] encodedLongsToSend = MessageHandler.xorMessageList(longsToSend);

                //Send them out
                out.writeObject(encodedLongsToSend);

                //Get echoed response
                long[] returnedLongs = (long[]) in.readObject();

                //Rotate key
                MessageHandler.xorShift();

                //Decode response
                long[] decodedLongs = MessageHandler.xorMessageList(returnedLongs);

                //Validate
                boolean allIsWell = true;
                for(int j = 0; j < longsToSend.length; j++) {
                    if(decodedLongs[j] != longsToSend[j]) {
                        allIsWell = false;
                        System.out.println("Mismatch.");
                    }
                }

                if(allIsWell) System.out.println("All is well.");

                out.flush();
                socket.close();

                System.out.println("----------------");
            }
        } catch (UnknownHostException e) {
            System.err.println("Unknown host: " + host);
            e.printStackTrace();
            System.exit(1);
        } catch (IOException e) {
            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(1);
        } catch (ClassNotFoundException e) {
            System.err.println("Class not found.");
            e.printStackTrace();
            System.exit(1);
        }
    }
}
