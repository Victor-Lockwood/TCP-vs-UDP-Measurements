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
    static final int port = 26901;

    static boolean IsRtt = true;

    /**
     * Server for UDP Echo.
     * @param args IsRtt - (optional) Whether to run in RTT mode.  Default is true.  Use false to run in throughput mode.
     */
    public static void main(String[] args) {
        //Referred to here: https://www.tutorialspoint.com/java_nio/java_nio_datagram_channel.htm
        try {
            DatagramChannel server = DatagramChannel.open();
            InetSocketAddress iAdd = new InetSocketAddress("localhost", port);
            server.bind(iAdd);
            System.out.println("Server Started: " + iAdd);

            for(;;) {
                ByteBuffer buffer = ByteBuffer.allocate(1024);

                //receive buffer from client.
                SocketAddress remoteAdd = server.receive(buffer);

                //change mode of buffer
                buffer.flip();

                long[] receivedMsgs = new long[128];

                for (int i = 0; i < receivedMsgs.length; i++) {
                    receivedMsgs[i] = buffer.getLong();
                }

                long[] msgs = MessageHandler.xorMessageList(receivedMsgs);
                boolean allIsWell = MessageHandler.validate(msgs);
                if(allIsWell) {
                    System.out.println("All is well.");
                } else {
                    System.out.println("Error in transmission.");
                }

                buffer.flip();
                buffer = ByteBuffer.allocate(1024);

                long[] encodedMessages = MessageHandler.xorMessageList(msgs);
                for(long msg: encodedMessages) buffer.putLong(msg);
                buffer.flip();

                server.send(buffer, remoteAdd);
            }
            //server.close();
        } catch (IOException e) {
            System.err.println("Couldn't get I/O for connection.");
            e.printStackTrace();
            System.exit(-1);
        }
    }
}
