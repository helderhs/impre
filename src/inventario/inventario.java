package inventario;

import java.io.IOException;  
import java.sql.Connection;  
import java.sql.DriverManager;  
import java.sql.SQLException;
import java.util.HashMap;  
import java.util.Map; 
import util.PegaLoja;
  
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
  
public class inventario extends HttpServlet {  
      
      
    public void doGet(HttpServletRequest request, HttpServletResponse response)  
    throws IOException, ServletException  {  
          
        //String[] vlParametro = request.getParameterValues("nome");  
    	String nomeS ="Q"+ request.getParameter("codig");
    	String tp = request.getParameter("tp");
    	String nl= request.getParameter("nl");
    	String cfor= request.getParameter("cfor");
    	String forn= request.getParameter("for");
    	
    	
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
        	
        	
        	String patchrelatorio = null;
        	if (Integer.parseInt(tp)==1){
        		patchrelatorio="relatorios/inventario/inventario1.jasper";
        	}
        	if (Integer.parseInt(tp)==2){
        		patchrelatorio="relatorios/inventario/inventario2.jasper";
        	}
        	if (Integer.parseInt(tp)==3){
        		patchrelatorio="relatorios/inventario/inventario3.jasper";
        	}
        	if (Integer.parseInt(tp)==4){
        		patchrelatorio="relatorios/inventario/inventariofor.jasper";
        	}
        	
        	
        	//	patchrelatorio="relatorios/inventario/inventario2.jasper";
        	
        	
            JasperReport relatorioJasper = (JasperReport)JRLoader.loadObject(  
                    context.getRealPath(patchrelatorio));  
        	
        	
            
            // par�metros, se houverem  
            Map parametros = new HashMap();  
            parametros.put("codig", nomeS); 
            parametros.put("nomeloja", nl); 
            parametros.put("nomefornecedor", forn); 
            parametros.put("codigfor", cfor); 
          //  parametros.put("SUBREPORT_DIR", "vendas/");  
              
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