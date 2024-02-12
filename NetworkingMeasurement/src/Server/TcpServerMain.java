package Server;

//Port range: 26900-26909

import Shared.MessageHandler;

import java.io.IOException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.net.ServerSocket;
import java.net.Socket;

public class TcpServerMain {
    static final int port = 26900;

    static boolean IsRtt = true;

    /**
     * Server for TCP Echo.
     * @param args IsRtt - (optional) Whether to run in RTT mode.  Default is true.  Use false to run in throughput mode.
     */
    public static void main(String[] args) {
        //RUN THROUGHPUT - use false
        if(args.length > 0) {
            IsRtt = Boolean.parseBoolean(args[0]);
        }

        try {
            ServerSocket serverSocket = new ServerSocket(port);
            System.out.println("Receiving connections on port " + port);
            if(IsRtt) {
                System.out.println("Running for RTT");
            } else {
                System.out.println("Running for throughput");
            }

            for(;;) {
                System.out.println("Key: " + MessageHandler.getKey());

                Socket socket = serverSocket.accept();
                System.out.println("Got connection on " + socket);

                ObjectOutputStream out = new ObjectOutputStream(socket.getOutputStream());
                ObjectInputStream in = new ObjectInputStream(socket.getInputStream());

                //Thanks to Antonio Artigas for helping me realize this loop is required
                do {

                    //Receive encoded longs
                    long[] receivedLongs = (long[]) in.readObject();

                    //Decode received longs
                    long[] decodedLongs = MessageHandler.xorMessageList(receivedLongs);

                    //Validate
                    boolean allIsWell = MessageHandler.validate(decodedLongs);


                    //Encode
                    if(IsRtt) {
                        long[] longsToSendBack = MessageHandler.xorMessageList(decodedLongs);

                        //Send them back
                        out.writeObject(longsToSendBack);
                    } else {
                        //Send acknowledgement back
                        long ok = 200;

                        out.writeObject(MessageHandler.xorMessage(ok));
                    }

                    out.flush();


                    System.out.println("-------------------");
                } while(!IsRtt);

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
