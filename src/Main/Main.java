package Main;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.net.Socket;
import java.net.UnknownHostException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.util.Scanner;

import discovery.CentralRegistry;
import discovery.FileData;
import discovery.Handshake;
import discovery.Node;
import discovery.messages.CentralRegistryRequest;
import discovery.messages.CentralRegistryResponse;
import discovery.messages.FileRequest;
import discovery.messages.FileResponse;
import discovery.messages.TransferRequest;
import discovery.messages.TransferResponse;
import p2p.BroadCastTransfer;
import p2p.ConnectionHandlerSequential;
import p2p.FileReciever;
import p2p.ObjectTransfer;
import testing.FileTesting;
import utils.Config;

public class Main {
	public static void main(String[] args) throws IOException {
        // Initialize nodes
        
        // args are as follows 
        // args[0] = central / peer -> decides the role
        // args[1] = IP of self ( for listening for connections)
		// args[2] = port of self
        // args[3] = only if it is peer // (central IP)
        // args[4] = only if  it is a peer (central port)
        
		
		
		if(args[0].equals("testing")) {
			String filePath = new File(Config.getTestDir(), args[1]).getPath();
			int maxLines = 1000; // Assume a maximum number of lines in the file
	        String[] paths = new String[maxLines]; // Create an array with the assumed size
	        int index = 0;

	        try (BufferedReader br = new BufferedReader(new FileReader(filePath))) {
	            String line;
	            while ((line = br.readLine()) != null) {
	                line = line.trim(); // Trim the line to remove any leading/trailing whitespace
	                if (!line.isEmpty()) { // Ignore empty lines
	                    if (index >= maxLines) {
	                        throw new RuntimeException("Exceeded maximum number of lines: " + maxLines);
	                    }
	                    paths[index++] = line; // Add the path to the array
	                }
	            }
	        } catch (IOException e) {
	            throw new RuntimeException("Failed to read the file: " + filePath, e);
	        }

	        // Resize the array to the actual number of paths read
	        String[] result = new String[index];
	        System.arraycopy(paths, 0, result, 0, index);
	        FileTesting.test(result);
		}
		
		
		if(args[0].equals("central")) {
        	Node central = new Node();
        	central.setPeerIP(args[1]);
        	central.setPeerPort(Integer.parseInt(args[2]));
        	CentralRegistry.start(central);
        }
        
   
        if(args[0].equals("peer")) {
        	// one does this
        	Node client = new Node();
        	client.setPeerIP(args[1]);
        	client.setPeerPort(Integer.parseInt(args[2]));
        	
        	
        	
			
        	
        	Node central = new Node();
        	central.setPeerIP(args[3]);
        	central.setPeerPort(Integer.parseInt(args[4]));
        	
        	
        	
        	
        	
        
            try {
            	
            	
            	
            	Handshake.setClient(client);
            	Handshake.setCentralRegistry(central);
            	
            	
            	
            	
            	Thread t = new Thread(() -> Handshake.start(client.getPeerPort() , client));
                t.start(); //this thread line will be started for each of the peer

                
                Scanner scanner = new Scanner(System.in);
                System.out.print("Enter command (upload <FilePath> or download <FileHash>): ");
                
                while (true) {
                    
                    String userInput = scanner.nextLine().trim();

                    // Exit condition
                    if (userInput.equalsIgnoreCase("exit")) {
                        System.out.println("Exiting program...");
                        break;
                    }

                    // Split the input into command and argument
                    String[] parts = userInput.split(" ");
                    if (parts.length < 2) {
                        System.out.println("Invalid command. Usage: upload <FilePath> or download <FileHash>");
                        continue;
                    }

                    String command = parts[0];
                    String argument = parts[1];

                    // Process the command
                    switch (command.toLowerCase()) {
                        case "upload":
                            // Start a new thread for upload
                        	String filePath = argument;
    						FileData fileupload = new FileData(filePath);
    
    						System.out.print("Set password for this file? (leave empty for no password): ");
							String password = scanner.nextLine().trim();
    
    						if (!password.isEmpty()) {
        						fileupload.setPasswordHash(FileData.hashPassword(password));
        						System.out.println("Password protection enabled");
    							}
    
    						System.out.println("The Hash of the File is " + fileupload.getFileHash());
    						Handshake.registerFile(fileupload , filePath);
    						break;
                        case "download":
							// Start a new thread for download
    						System.out.print("File password (leave empty if none): ");
    						String downloadPassword = scanner.nextLine().trim();
    						FileReciever.downloadFile(argument, central, downloadPassword);
							                            
                            break;
                        case "broadcastfile":
                        	FileData f = new FileData(argument);
                			
                			System.out.println("The File Hash of the File to be broadcasted is " + f.getFileHash());
                			System.out.println("Type broadcast to enter broadcasting period");
                			
                			userInput = scanner.nextLine().trim();
                        	BroadCastTransfer.BroadcastFile(f , Handshake.getClient() , argument);
                        	break;
                        
                        case "broadcastrecieve":
                        	BroadCastTransfer.RecieveFile(argument);
                        	break;
                        	
                        default:
                            System.out.println("Invalid command. Usage: upload <FilePath> or download <FileHash>");
                            break;
                    }
                }

                scanner.close();
               

                
            } catch (IOException e) {
                e.printStackTrace();
            }
        }

        
//        System.out.println("GO CHECK README FOR TUTORIAL");
        
        
      
    }
}