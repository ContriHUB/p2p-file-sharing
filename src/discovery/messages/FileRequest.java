package discovery.messages;

import java.io.Serializable;
import java.security.PublicKey;

import discovery.FileData;
import discovery.Node;

public class FileRequest implements Serializable{
	public FileData FileData;
	public Node RequestingNode;
	public PublicKey pub;
	public String passwordAttempt; 
	
	public FileRequest(FileData f , Node n , String password) { 
    this.FileData = f;
    this.RequestingNode = n;
    this.passwordAttempt = password;
	}
}
