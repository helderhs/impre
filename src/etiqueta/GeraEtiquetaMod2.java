package etiqueta;

import java.io.IOException;  
import java.sql.Connection;  
import java.sql.DriverManager;  
import java.util.HashMap;  
import java.util.Map;  
  
import javax.servlet.ServletContext;  
import javax.servlet.ServletException;  
import javax.servlet.ServletOutputStream;  
import javax.servlet.http.HttpServlet;  
import javax.servlet.http.HttpServletRequest;  
import javax.servlet.http.HttpServletResponse;  
  
import net.sf.jasperreports.engine.JRException;  
import net.sf.jasperreports.engine.JasperReport;  
import net.sf.jasperreports.engine.JasperRunManager;  
import net.sf.jasperreports.engine.util.JRLoader;  
//import org.jfree.chart.servlet.ServletUtilities;  
  
public class GeraEtiquetaMod2 extends HttpServlet {  
      
      
    public void doGet(HttpServletRequest request, HttpServletResponse response)  
    throws IOException, ServletException  {  
          
        //String[] vlParametro = request.getParameterValues("nome");  
    	String nomeS = request.getParameter("codig");  
        // obt�m a conex�o com o banco de dados  
        Connection conn = null;  
        try {  
            Class.forName("org.firebirdsql.jdbc.FBDriver");  
            conn = DriverManager.getConnection(  
                    "jdbc:firebirdsql:localhost/3050:C://banco//BD.FDB?defaultResultSetHoldable=True", // coloque o IP se n�o for usado localhost  
                    "sysdba",        // mude para o nome do usu�rio do seu bd  
                    "masterkey");   // mude para a senha deste usu�rio  
        } catch (Exception e) {  
            System.out.println("Erro ao obter conexao via DriverManagerrrr: "                      
                    + e.getMessage());  
        }  
          
        // gera o relat�rio  
        ServletContext context = getServletContext();  
        byte[] bytes = null;  
        try {  
              
              
            // carrega os arquivos jasper  
            JasperReport relatorioJasper = (JasperReport)JRLoader.loadObject(  
                    context.getRealPath("relatorios/etiquetas/etiquetaMod2.jasper"));  
             
            
            // par�metros, se houverem  
            Map parametros = new HashMap();  
            parametros.put("Codig", nomeS); 
            parametros.put("SUBREPORT_DIR", "etiquetas/");  
              
            // direciona a sa�da do relat�rio para um stream  
            bytes = JasperRunManager.runReportToPdf(relatorioJasper,parametros,conn);  
            
//*****************************************************************************************
   /*         
            // carrega os arquivos jasper  
            JasperReport relatorioJasper2 = (JasperReport)JRLoader.loadObject(  
                    context.getRealPath("/WEB-INF/Recibovd_subreport1.jasper"));  
              
            // par�metros, se houverem  
            Map parametros2 = new HashMap();  
            parametros2.put("Codig", nomeS);  
              
            // direciona a sa�da do relat�rio para um stream  
            bytes = JasperRunManager.runReportToPdf(relatorioJasper2,parametros2,conn);  
 //****************************************************           */
            
        } catch (JRException e) {  
            e.printStackTrace();  
        }  
        if (bytes != null && bytes.length > 0) {  
            // envia o relat�rio em formato PDF para o browser  
            response.setContentType("application/pdf");  
              
            response.setContentLength(bytes.length);  
            ServletOutputStream ouputStream = response.getOutputStream();  
            ouputStream.write(bytes, 0, bytes.length);  
            ouputStream.flush();  
            ouputStream.close();  
        }  
          
    }  
  
    
}  