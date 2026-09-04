package util;

import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Conexao {

	public Connection conexao = null;
	String status = null;

	public String abrirConexao() {
		status = "Falha na conexão.";
		String banco = null;
		

		try {

			// Comando responsavel pelo reconhecimento do driver jdbc
			// OBS: baixar o driver relativo a versão do JDK que esta utilizando
			Class.forName("org.firebirdsql.jdbc.FBDriver");
			// Define a localização do banco de dados, usuario e senha
			conexao = DriverManager.getConnection(
					//"jdbc:firebirdsql:187.92.84.237/3050:C://banco//BD.FDB", "sysdba", "masterkey");
					//"jdbc:firebirdsql:204.93.216.8/3050:C://banco//BD.FDB", "sysdba", "masterkey");
					"jdbc:firebirdsql:localhost/3050:C://banco//BD.FDB", "sysdba", "masterkey");
					//"jdbc:firebirdsql:localhost/3050:Users//geovani//Flex//banco//BD.FDB", "sysdba", "masterkey");
			status = "Conectado com sucesso.";
		} catch (ClassNotFoundException excUm) {
			excUm.printStackTrace();
		} catch (SQLException excDois) {
			excDois.printStackTrace();
		}
		return status;
	}

	public String fecharConexao() {
		status = "Falha ao finalizar conexão.";

		try {
			// Finaliza conexão com banco de dados
			conexao = null;
			status = "Conexão finalizada com sucesso.";
		} catch (Exception exc) {
			exc.printStackTrace();
		}
		return status;
	}
}
