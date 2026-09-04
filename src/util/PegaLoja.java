package util;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class PegaLoja {

	
	public static void main(String[] args) throws SQLException {
		//System.out.print(pegaloja(2));
	}
	
public  String pegaloja(int loja) throws SQLException{
		
		Conexao conect = new Conexao();
		conect.abrirConexao();
		String nome = null;
		
		Statement status = conect.conexao.createStatement ();
        ResultSet resultado = status.executeQuery ( "select nome from cad_loja where codigo="+loja);
        
        while ( resultado.next () ) {
      	
      	  nome=( resultado.getString ( "nome" ) ); 
        }
        conect.fecharConexao();
		return (nome);
		
	}
	
}
