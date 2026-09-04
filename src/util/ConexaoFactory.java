package util;

import java.sql.Connection;  
import java.sql.DriverManager;  
import java.sql.SQLException;  
  
public class ConexaoFactory {  
      
    public ConexaoFactory(){  
        init();  
    }  
      
    static Connection con = null;  
    
    
    
    public void init(){  
        try {  
            Class.forName("org.firebirdsql.jdbc.FBDriver");  
        } catch (ClassNotFoundException e) {  
            System.out.println("Ocorreu erro ao carregar o driver!" + e.getMessage());  
        }  
    }  
      
    public static Connection getConnection(){  
        try {  
          if((con == null)||(con.isClosed())){  
            con = DriverManager.getConnection("jdbc:firebirdsql:localhost/3050:C://banco//BD.FDB","sysdba","masterkey");  
            System.out.println("Conexão obtida com sucesso!");  
          }  
  
        } catch (SQLException e) {  
            System.out.println("SQLException"+e.getMessage());  
        }catch (Exception e) {  
            System.out.println("SQLException"+e.getMessage());  
        }  
        return con;  
    }  
      
    public void closeConnection(){  
        try {  
            if((con == null)&&(!con.isClosed())){  
                con.close();  
                System.out.println("Conexão encerrada!");  
            }  
        } catch (Exception e) {  
            System.out.println("SQLException"+e.getMessage());  
        }  
    }  
}  