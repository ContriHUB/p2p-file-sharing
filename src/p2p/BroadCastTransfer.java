package p2p;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.List;

import discovery.FileData;
import discovery.Handshake;
import discovery.Node;
import discovery.messages.BroadcastBeacon;
import utils.Config;
import utils.UserExperience;

/**
 * Broadcast file transfer using TCP for reliable delivery
 * Replaced the old UDP-based implementation
 */
public class BroadCastTransfer {

    /**
     * Broadcast a file to all interested peers using reliable TCP
     */
    public static void BroadcastFile(FileData f, Node client, String filePath) {
        UserExperience.printSeparator();
        System.out.println("==> BROADCAST MODE: " + f.getFileName());
        UserExperience.printStatus("File Hash: " + f.getFileHash());
        UserExperience.printStatus("File Size: " + UserExperience.formatBytes(f.getFileSize()));
        UserExperience.printSeparator();

        try {
            // Step 1: Send beacon to announce file
            UserExperience.printStatus("Broadcasting announcement beacon...");
            BroadcastBeacon beacon = new BroadcastBeacon(f, client);

            for (int i = 0; i < Config.getBroadcastCount(); i++) {
                ObjectTransfer.sendObjectBroadcast(beacon, Config.getBroadcastListeningPort());
                Thread.sleep(100);
            }

            UserExperience.printSuccess("Beacon sent " + Config.getBroadcastCount() + " times");

            // Step 2: Wait for peers to register
            UserExperience.printStatus("Waiting " + (Config.getRegistrationTimeout()/1000) + " seconds for peer registrations...");
            List<PeerRegistration> registeredPeers = collectRegistrations();

            if (registeredPeers.isEmpty()) {
                UserExperience.printWarning("No peers registered for this broadcast");
                UserExperience.printSeparator();
                return;
            }

            UserExperience.printSuccess(registeredPeers.size() + " peer(s) registered!");
            UserExperience.printSeparator();

            // Step 3: Send file to each peer via reliable TCP
            System.out.println("==> Starting file transfers...");
            int successCount = 0;
            int failCount = 0;

            for (int i = 0; i < registeredPeers.size(); i++) {
                PeerRegistration peer = registeredPeers.get(i);
                UserExperience.printStatus("Peer " + (i+1) + "/" + registeredPeers.size() +
                        ": " + peer.peerNode.getPeerIP() + ":" + peer.transferPort);

                try {
                    ConnectionHandlerSequential.sendFile(
                        peer.peerNode.getPeerIP(),
                        peer.transferPort,
                        filePath,
                        peer.publicKey
                    );
                    successCount++;
                    UserExperience.printSuccess("Transfer complete");
                } catch (Exception e) {
                    failCount++;
                    UserExperience.printWarning("Transfer failed: " + e.getMessage());
                }

                UserExperience.printSeparator();
            }

            // Final summary
            System.out.println("==> BROADCAST COMPLETE");
            UserExperience.printSuccess("Successful: " + successCount + "/" + registeredPeers.size());
            if (failCount > 0) {
                UserExperience.printWarning("Failed: " + failCount + "/" + registeredPeers.size());
            }
            UserExperience.printSeparator();

        } catch (InterruptedException e) {
            System.err.println("Broadcast error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Receive a broadcast file
     */
    public static void RecieveFile(String fileHash) {
        UserExperience.printSeparator();
        System.out.println("==> LISTENING FOR BROADCAST: " + fileHash);
        UserExperience.printStatus("Waiting for beacon...");

        try {
            // Step 1: Wait for beacon
            BroadcastBeacon beacon = (BroadcastBeacon) ObjectTransfer.recieveObjectBroadcast(Config.getBroadcastListeningPort());

            if (!beacon.file.getFileHash().equals(fileHash)) {
                UserExperience.printWarning("Received beacon for different file: " + beacon.file.getFileHash());
                UserExperience.printSeparator();
                return;
            }

            UserExperience.printSuccess("Beacon received!");
            UserExperience.printStatus("File: " + beacon.file.getFileName());
            UserExperience.printStatus("Size: " + UserExperience.formatBytes(beacon.file.getFileSize()));
            UserExperience.printStatus("From: " + beacon.sendingPeer.getPeerIP());
            UserExperience.printSeparator();

            // Step 2: Register with sender
            UserExperience.printStatus("Registering with sender...");
            boolean registered = registerWithSender(beacon.sendingPeer, beacon.file);

            if (!registered) {
                UserExperience.printWarning("Failed to register with sender");
                UserExperience.printSeparator();
                return;
            }

            UserExperience.printSuccess("Registration successful");
            UserExperience.printStatus("Waiting for file transfer...");
            UserExperience.printSeparator();

        } catch (Exception e) {
            System.err.println("Error receiving broadcast: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Collect peer registrations for the specified timeout period
     */
    private static List<PeerRegistration> collectRegistrations() {
        List<PeerRegistration> peers = new ArrayList<>();

        try (ServerSocket registrationSocket = new ServerSocket(Config.getRegistrationPort())) {
            registrationSocket.setSoTimeout(Config.getRegistrationTimeout());

            long startTime = System.currentTimeMillis();
            int peerCount = 0;

            while (System.currentTimeMillis() - startTime < Config.getRegistrationTimeout()) {
                try {
                    Socket socket = registrationSocket.accept();

                    Object obj = ObjectTransfer.receiveObject(socket);
                    if (obj instanceof PeerRegistration) {
                        PeerRegistration reg = (PeerRegistration) obj;
                        peers.add(reg);
                        peerCount++;
                        System.out.println("[INFO] Peer " + peerCount + " registered: " +
                                reg.peerNode.getPeerIP() + ":" + reg.transferPort);
                    }

                    socket.close();

                } catch (java.net.SocketTimeoutException e) {
                    break;
                } catch (IOException | ClassNotFoundException e) {
                    System.err.println("Error accepting registration: " + e.getMessage());
                }
            }

        } catch (IOException e) {
            System.err.println("Error creating registration socket: " + e.getMessage());
            e.printStackTrace();
        }

        return peers;
    }

    /**
     * Register with the sender to receive the broadcast file
     */
    private static boolean registerWithSender(Node sender, FileData file) {
        try {
            KeyPairGenerator keyPairGenerator = KeyPairGenerator.getInstance("RSA");
            keyPairGenerator.initialize(2048);
            KeyPair keys = keyPairGenerator.generateKeyPair();

            Node ourNode = Handshake.getClient();
            int transferPort = findAvailablePort();

            PeerRegistration registration = new PeerRegistration(ourNode, transferPort, keys.getPublic());

            Socket socket = new Socket(sender.getPeerIP(), Config.getRegistrationPort());
            ObjectTransfer.sendObject(socket, registration);
            socket.close();

            // Start listening for the file transfer
            Thread receiverThread = new Thread(() -> {
                String fileName = file.getFileName();
                String filePath = new java.io.File(Config.getDownloadsDir(), fileName).getPath();

                try {
                    ConnectionHandlerSequential.receiveFile(transferPort, filePath, keys.getPrivate());
                    Handshake.registerFile(file, filePath);
                } catch (Exception e) {
                    System.err.println("Error receiving broadcast file: " + e.getMessage());
                    e.printStackTrace();
                }
            });
            receiverThread.start();

            return true;

        } catch (IOException | NoSuchAlgorithmException e) {
            System.err.println("Registration error: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Find an available port for receiving
     */
    private static int findAvailablePort() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException e) {
            return 8000 + (int)(Math.random() * 2000);
        }
    }

    /**
     * Inner class to hold peer registration information
     */
    static class PeerRegistration implements java.io.Serializable {
        Node peerNode;
        int transferPort;
        java.security.PublicKey publicKey;

        public PeerRegistration(Node node, int port, java.security.PublicKey key) {
            this.peerNode = node;
            this.transferPort = port;
            this.publicKey = key;
        }
    }
}