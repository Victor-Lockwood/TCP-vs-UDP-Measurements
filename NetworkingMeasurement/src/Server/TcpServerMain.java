package Server;

//Port range: 26900-26909

import Shared.MessageHandler;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;

public class TcpServerMain {
    static final int port = 26900;

    static boolean IsRtt = true;

    static boolean IsDone = false;

    public static int Size;

    public static int NumberOfMessages;

    /**
     * Server for TCP Echo.
     * @param args IsRtt - (optional) Whether to run in RTT mode.  Default is true.  Use false to run in throughput mode.
     */
    public static void main(String[] args) {
        //RUN RTT - true 1024
        //RUN THROUGHPUT - use false

        // false 1024
        // false 64
        // false 256
        if(args.length > 0) {
            IsRtt = Boolean.parseBoolean(args[0]);
        } if(args.length > 1) {
            Size = Integer.parseInt(args[1]);
        } if(args.length > 2) {
            NumberOfMessages = Integer.parseInt(args[2]);
        }

        try {
            ServerSocket serverSocket = new ServerSocket(port);
            System.out.println("Receiving connections on port " + port);
            if(IsRtt) {
                System.out.println("Running for RTT");
            } else {
                System.out.println("Running for throughput");
            }

            while(!IsDone){
                //System.out.println("Key: " + MessageHandler.getKey());

                Socket socket = serverSocket.accept();
                //System.out.println("Got connection on " + socket);

                DataOutputStream out = new DataOutputStream(socket.getOutputStream());
                DataInputStream in = new DataInputStream(socket.getInputStream());

                out.flush();
                //Thanks to Antonio Artigas for helping me realize this loop is required
                while(true) {

                    //Get the longs from our input stream.
                    long[] receivedLongs = MessageHandler.getLongsFromInputStream(Size, in);

                    //Decode received longs
                    long[] decodedLongs = MessageHandler.xorMessageList(receivedLongs);

                    //Validate
                    boolean allIsWell = MessageHandler.validate(decodedLongs);


                    //Encode
                    if(decodedLongs.length > 0 && decodedLongs[0] == -1) {
                        IsDone = true;
                        break;
                    } else if(IsRtt) {
                        //Encode the longs and convert them to bytes for transmission back
                        byte[] response = MessageHandler.packageLongsForTransmission(decodedLongs, Size);

                        //Send them back
                        out.write(response);
                    } else {
                        //Send acknowledgement back
                        long[] ok = new long[] {200};
                        if(!allIsWell) ok = new long[] {-1};

                        byte[] bytes = MessageHandler.packageLongsForTransmission(ok, Long.BYTES);

                        out.write(bytes);
                    }

                    out.flush();

                }

                out.flush();
                socket.close();
            }

        } catch (IOException e) {

            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(-1);

        }
    }
}
