import java.io.IOException;  
import java.sql.Connection;  
import java.sql.DriverManager;  
import java.util.HashMap;  
import java.util.Map;  
  
import javax.servlet.ServletContext;  
import javax.servlet.ServletException;  
import javax.servlet.ServletInputStream;  
import javax.servlet.ServletOutputStream;  
import javax.servlet.http.HttpServlet;  
import javax.servlet.http.HttpServletRequest;  
import javax.servlet.http.HttpServletResponse;  
  
import net.sf.jasperreports.engine.JRException;  
import net.sf.jasperreports.engine.JasperReport;  
import net.sf.jasperreports.engine.JasperRunManager;  
import net.sf.jasperreports.engine.util.JRLoader;  
//import org.jfree.chart.servlet.ServletUtilities;  
  
public class etiqueta extends HttpServlet {  
      
      
    public void doGet(HttpServletRequest request, HttpServletResponse response)  
    throws IOException, ServletException  {  
          
        //String[] vlParametro = request.getParameterValues("nome");  
    	String nomeS = request.getParameter("codig");  
        // obtém a conexão com o banco de dados  
        Connection conn = null;  
        try {  
            Class.forName("org.firebirdsql.jdbc.FBDriver");  
            conn = DriverManager.getConnection(  
                    "jdbc:firebirdsql:localhost/3050:C://banco//BD.FDB?defaultResultSetHoldable=True", // coloque o IP se não for usado localhost  
                    "sysdba",        // mude para o nome do usuário do seu bd  
                    "masterkey");   // mude para a senha deste usuário  
        } catch (Exception e) {  
            System.out.println("Erro ao obter conexao via DriverManager: "                      
                    + e.getMessage());  
        }  
          
        // gera o relatório  
        ServletContext context = getServletContext();  
        byte[] bytes = null;  
        try {  
              
              
            // carrega os arquivos jasper  
            JasperReport relatorioJasper = (JasperReport)JRLoader.loadObject(  
                    context.getRealPath("/WEB-INF/report18.jasper"));  
              
            // parâmetros, se houverem  
            Map parametros = new HashMap();  
            parametros.put("Codig", nomeS);  
              
            // direciona a saída do relatório para um stream  
            bytes = JasperRunManager.runReportToPdf(relatorioJasper,parametros,conn);  
            
//*****************************************************************************************
   /*         
            // carrega os arquivos jasper  
            JasperReport relatorioJasper2 = (JasperReport)JRLoader.loadObject(  
                    context.getRealPath("/WEB-INF/Recibovd_subreport1.jasper"));  
              
            // parâmetros, se houverem  
            Map parametros2 = new HashMap();  
            parametros2.put("Codig", nomeS);  
              
            // direciona a saída do relatório para um stream  
            bytes = JasperRunManager.runReportToPdf(relatorioJasper2,parametros2,conn);  
 //****************************************************           */
            
        } catch (JRException e) {  
            e.printStackTrace();  
        }  
        if (bytes != null && bytes.length > 0) {  
            // envia o relatório em formato PDF para o browser  
            response.setContentType("application/pdf");  
              
            response.setContentLength(bytes.length);  
            ServletOutputStream ouputStream = response.getOutputStream();  
            ouputStream.write(bytes, 0, bytes.length);  
            ouputStream.flush();  
            ouputStream.close();  
        }  
          
    }  
  
    
}  