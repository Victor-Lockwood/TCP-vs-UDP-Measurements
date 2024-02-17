package Server;

import Shared.MessageHandler;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.DatagramChannel;
import java.util.ArrayList;
import java.util.List;

public class UdpServerMain {
    public static final int port = 26901;

    public static boolean IsRtt = true;

    public static boolean IsDone = false;

    public static int Size;

    public static int NumberOfMessages;

    public static String Host = "localhost";

    /**
     * Server for UDP Echo.
     * @param args IsRtt - (optional) Whether to run in RTT mode.  Default is true.  Use false to run in throughput mode.
     */
    public static void main(String[] args) {
        // false 1024
        // false 64
        // false 256
        if(args.length > 0) {
            IsRtt = Boolean.parseBoolean(args[0]);
        } if(args.length > 1) {
            Size = Integer.parseInt(args[1]);
        } if(args.length > 2) {
            NumberOfMessages = Integer.parseInt(args[2]);
        } if (args.length > 3) {
            Host = args[3];
        }

        //Referred to here: https://www.tutorialspoint.com/java_nio/java_nio_datagram_channel.htm
        try {
            DatagramChannel server = DatagramChannel.open();
            InetSocketAddress iAdd = new InetSocketAddress(Host, port);
            server.bind(iAdd);
            System.out.println("Server Started: " + iAdd);
            if(IsRtt) {
                System.out.println("Running for RTT");
            } else {
                System.out.println("Running for throughput");
            }

            while(!IsDone) {
                ByteBuffer buffer = ByteBuffer.allocate(Size);

                //receive buffer from client.
                SocketAddress remoteAdd = server.receive(buffer);

                //change mode of buffer
                buffer.flip();

                long[] msgs = MessageHandler.getAndDecodeLongsFromBuffer(Size, buffer);

                boolean allIsWell = MessageHandler.validate(msgs);

                if(msgs.length > 0 && msgs[0] == -1) {
                    System.out.println("Received stop signal");
                    IsDone = true;
                    break;
                } else if(IsRtt) {
                    buffer.flip();
                    buffer = ByteBuffer.allocate(Size);
                    byte[] bytes = MessageHandler.packageLongsForTransmission(msgs, Size);

                    buffer.put(bytes);
                    buffer.flip();

                    server.send(buffer, remoteAdd);
                } else {
                    ByteBuffer ackBuffer = ByteBuffer.allocate(Long.BYTES);

                    //Acknowledgement
                    long[] ok = new long[] {200};
                    if(!allIsWell) ok = new long[] {-1};
                    byte[] bytes = MessageHandler.packageLongsForTransmission(ok, Long.BYTES);

                    ackBuffer.put(bytes);
                    ackBuffer.flip();

                    server.send(ackBuffer, remoteAdd);
                }

            }

            server.close();
        } catch (IOException e) {
            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(-1);
        }
    }
}
