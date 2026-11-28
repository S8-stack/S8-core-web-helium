package com.s8.core.web.helium.tests.base;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;


public class Receiver {

	    public static void main(String[] args) throws IOException {
	        ServerSocketChannel serverChannel = ServerSocketChannel.open();
	        serverChannel.bind(new InetSocketAddress(9999));
	        serverChannel.configureBlocking(false);

	        System.out.println("Echo server listening on port 9999...");

	        ByteBuffer buffer = ByteBuffer.allocate(256);

	        while (true) {
	            SocketChannel socketChannel = serverChannel.accept(); // non-blocking

	            if (socketChannel != null) {
	                socketChannel.configureBlocking(false);

	                while (true) {
	                    buffer.clear();
	                    int read = socketChannel.read(buffer);

	                    if (read == -1) {
	                        System.out.println("Client disconnected: " + socketChannel.getRemoteAddress());
	                        socketChannel.close();
	                        break;
	                    }

	                    if (read > 0) {
	                        buffer.flip();
	                        System.out.println("Received: " + new String(buffer.array(), 0, buffer.limit()));
	                        
	                        // Echo back
	                        buffer.rewind();
	                        socketChannel.write(buffer);
	                    }

	                    // Small sleep to prevent busy loop (in real apps use Selector)
	                    try { Thread.sleep(10); } catch (InterruptedException ignored) {}
	                }
	            }

	            // Prevent tight loop when no client
	            try { Thread.sleep(10); } catch (InterruptedException ignored) {}
	        }
	    }
	
}
