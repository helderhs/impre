package compras;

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
  
public class Compra2 extends HttpServlet {  
      
      
    public void doGet(HttpServletRequest request, HttpServletResponse response)  
    throws IOException, ServletException  {  
          
        //String[] vlParametro = request.getParameterValues("nome");  
    	String nomeS = request.getParameter("codig");  
    	String loja = "qtde_l"+request.getParameter("lj"); 
    	String nl = request.getParameter("nl"); 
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
          
        
        
       String SQL;
       
       SQL="select ccb.codigo,ccb.codfor,ccb.nomefor,ccb.data,ccb.total,ccb.dcto,ccb.descpor,ccb.descvl,ccb.totalliquido,cpp.*," +
       		" cpp.qtde_l"+loja+" as qtdeloja  FROM compra_cabecalho ccb, compra_produtos cpp where cpp.codcompra=ccb.codigo and cpp.codcompra="+nomeS+" and qtde_l"+loja+" > 0 order by cpp.seq";
    		
        System.out.println(SQL);
        
        
        
        
        // gera o relat�rio  
        ServletContext context = getServletContext();  
        byte[] bytes = null;  
        try {  
              
              
            // carrega os arquivos jasper  
            JasperReport relatorioJasper = (JasperReport)JRLoader.loadObject(  
                    context.getRealPath("relatorios/compras/Compra2.jasper"));  
             
            
            // par�metros, se houverem  
            Map parametros = new HashMap();  
            parametros.put("codig", nomeS); 
            parametros.put("lj", loja);
            parametros.put("nomeloja", nl);
          //  parametros.put("SUBREPORT_DIR", "vendas/");  
              
            // direciona a sa�da do relat�rio para um stream  
            bytes = JasperRunManager.runReportToPdf(relatorioJasper,parametros,conn);  
            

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