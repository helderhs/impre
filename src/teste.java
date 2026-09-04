import java.sql.Date;
import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;


public class teste {
	

	
	public static void main(String[] args) {
		
	
	
	
	String nomee = "03/07/2011";  
	Date nomeS;
	
	DateFormat formatter = new SimpleDateFormat("MM/dd/yy");  
	try {
		Date date = (Date)formatter.parse(nomee);
	} catch (ParseException e) {
		// TODO Auto-generated catch block
		e.printStackTrace();
	}  
//	System.out.print());
	
	}
}
