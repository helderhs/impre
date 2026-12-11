package util;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;

import javax.servlet.ServletContext;
import javax.servlet.ServletException;
import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JRParameter;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.JasperRunManager;
import net.sf.jasperreports.engine.util.JRLoader;

/**
 * Servlet Dinâmico / Router para execução de relatórios JasperReports.
 * Compatível com chamadas diretas (/jasper/modulo/relatorio)
 * e chamadas no padrão JasperServer (/flow.html?reportUnit=/lojasbb/modulo/relatorio).
 */
public class JasperServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private String dbHost = "localhost";

    @Override
    public void init() throws ServletException {
        super.init();
        String host = getInitParameter("dbHost");
        if (host != null && !host.trim().isEmpty()) {
            dbHost = host.trim();
        }
        Locale.setDefault(new Locale("pt", "BR"));
        TimeZone.setDefault(TimeZone.getTimeZone("America/Sao_Paulo"));
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processarRequisicao(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        processarRequisicao(request, response);
    }

    private void processarRequisicao(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("ISO-8859-1");

        // 1. Identificar o caminho do relatório solicitado
        String reportPath = extrairCaminhoRelatorio(request);
        if (reportPath == null || reportPath.trim().isEmpty()) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST,
                    "Caminho do relatório não informado. Use /jasper/<modulo>/<relatorio> ou ?reportUnit=<caminho>");
            return;
        }

        // Normalizar caminho (remover barras iniciais, prefixo lojasbb/ e extensão .jasper/.jrxml)
        reportPath = normalizarCaminho(reportPath);

        ServletContext context = getServletContext();

        // 2. Localizar o arquivo .jasper em WebContent/jasper ou WebContent/relatorios
        File jasperFile = localizarArquivoJasper(context, reportPath);
        if (jasperFile == null || !jasperFile.exists()) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND,
                    "Relatório não encontrado: " + reportPath + ".jasper");
            return;
        }

        Connection conn = null;
        try {
            // 3. Obter conexão com o Firebird
            conn = obterConexao();
            if (conn == null) {
                response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                        "Não foi possível obter conexão com o banco de dados Firebird.");
                return;
            }

            // 4. Carregar o JasperReport
            JasperReport jasperReport = (JasperReport) JRLoader.loadObject(jasperFile);

            // 5. Mapear e converter parâmetros da requisição para os tipos esperados pelo relatório
            Map<String, Object> parametrosRelatorio = montarParametros(request, jasperReport, jasperFile);

            // 6. Gerar o PDF
            byte[] bytesPdf = JasperRunManager.runReportToPdf(jasperReport, parametrosRelatorio, conn);

            if (bytesPdf != null && bytesPdf.length > 0) {
                response.setContentType("application/pdf");
                response.setContentLength(bytesPdf.length);
                response.setHeader("Content-Disposition", "inline; filename=\"" + jasperFile.getName().replaceAll("(?i)\\.jasper$", ".pdf") + "\"");
                response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
                response.setHeader("Pragma", "no-cache");
                response.setDateHeader("Expires", 0);

                ServletOutputStream out = response.getOutputStream();
                out.write(bytesPdf, 0, bytesPdf.length);
                out.flush();
                out.close();
            } else {
                response.sendError(HttpServletResponse.SC_NO_CONTENT, "O relatório não retornou dados.");
            }

        } catch (JRException e) {
            e.printStackTrace();
            if (e.getMessage() != null && e.getMessage().contains("The document has no pages")) {
                response.sendError(HttpServletResponse.SC_NO_CONTENT, "O relatório não retornou dados para os filtros informados.");
            } else {
                response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Erro ao gerar relatório Jasper: " + e.getMessage());
            }
        } catch (Exception e) {
            e.printStackTrace();
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Erro interno: " + e.getMessage());
        } finally {
            if (conn != null) {
                try {
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    private String extrairCaminhoRelatorio(HttpServletRequest request) {
        // Opção A: Parâmetro padrão do JasperServer (reportUnit)
        String reportUnit = request.getParameter("reportUnit");
        if (reportUnit != null && !reportUnit.trim().isEmpty()) {
            return reportUnit;
        }

        // Opção B: Parâmetros alternativos (relatorio ou report)
        String relatorio = request.getParameter("relatorio");
        if (relatorio != null && !relatorio.trim().isEmpty()) {
            return relatorio;
        }
        String report = request.getParameter("report");
        if (report != null && !report.trim().isEmpty()) {
            return report;
        }

        // Opção C: PathInfo na URL (/jasper/modulo/relatorio)
        String pathInfo = request.getPathInfo();
        if (pathInfo != null && !pathInfo.trim().isEmpty()) {
            // Se tiver & ou ? dentro do pathInfo (ex: /jasper/vendas/RelatorioVendas&output=pdf...), corta antes
            int ampIdx = pathInfo.indexOf('&');
            int qIdx = pathInfo.indexOf('?');
            int cut = -1;
            if (ampIdx != -1 && qIdx != -1) {
                cut = Math.min(ampIdx, qIdx);
            } else if (ampIdx != -1) {
                cut = ampIdx;
            } else if (qIdx != -1) {
                cut = qIdx;
            }
            if (cut != -1) {
                return pathInfo.substring(0, cut);
            }
            return pathInfo;
        }

        return null;
    }

    private String normalizarCaminho(String path) {
        String p = path.replace('\\', '/').trim();
        while (p.startsWith("/")) {
            p = p.substring(1);
        }
        if (p.toLowerCase().startsWith("lojasbb/")) {
            p = p.substring("lojasbb/".length());
        }
        if (p.toLowerCase().endsWith(".jasper")) {
            p = p.substring(0, p.length() - 7);
        } else if (p.toLowerCase().endsWith(".jrxml")) {
            p = p.substring(0, p.length() - 6);
        }
        return p;
    }

    private File localizarArquivoJasper(ServletContext context, String reportPath) {
        // Tentativa 1: WebContent/jasper/<reportPath>.jasper
        String path1 = context.getRealPath("jasper/" + reportPath + ".jasper");
        if (path1 != null) {
            File f1 = new File(path1);
            if (f1.exists()) return f1;
        }

        // Tentativa 2: WebContent/relatorios/<reportPath>.jasper
        String path2 = context.getRealPath("relatorios/" + reportPath + ".jasper");
        if (path2 != null) {
            File f2 = new File(path2);
            if (f2.exists()) return f2;
        }

        // Tentativa 3: Se não tiver pasta, buscar dentro das subpastas de jasper/
        if (!reportPath.contains("/")) {
            String jasperDir = context.getRealPath("jasper");
            if (jasperDir != null) {
                File jDir = new File(jasperDir);
                if (jDir.exists()) {
                    File found = buscarArquivoRecursivo(jDir, reportPath + ".jasper");
                    if (found != null) return found;
                }
            }
        }

        return null;
    }

    private File buscarArquivoRecursivo(File dir, String nomeArquivo) {
        File[] files = dir.listFiles();
        if (files == null) return null;
        for (File f : files) {
            if (f.isDirectory()) {
                File res = buscarArquivoRecursivo(f, nomeArquivo);
                if (res != null) return res;
            } else if (f.getName().equalsIgnoreCase(nomeArquivo)) {
                return f;
            }
        }
        return null;
    }

    private Map<String, Object> montarParametros(HttpServletRequest request, JasperReport jasperReport, File jasperFile) {
        Map<String, Object> params = new HashMap<String, Object>();

        // Locale Brasil (pt_BR) e TimeZone para que datas e dias da semana venham em português
        Locale ptBr = new Locale("pt", "BR");
        params.put(JRParameter.REPORT_LOCALE, ptBr);
        params.put("REPORT_LOCALE", ptBr);
        TimeZone tz = TimeZone.getTimeZone("America/Sao_Paulo");
        params.put(JRParameter.REPORT_TIME_ZONE, tz);
        params.put("REPORT_TIME_ZONE", tz);

        // Diretório para sub-relatórios (com barra final)
        String subreportDir = jasperFile.getParentFile().getAbsolutePath() + File.separator;
        params.put("SUBREPORT_DIR", subreportDir);

        // Mapear os parâmetros esperados pelo relatório compilado
        Map<String, Class<?>> tiposParametros = new HashMap<String, Class<?>>();
        JRParameter[] jrParams = jasperReport.getParameters();
        if (jrParams != null) {
            for (JRParameter p : jrParams) {
                tiposParametros.put(p.getName().toLowerCase(), p.getValueClass());
            }
        }

        // 1. Coletar parâmetros padrão da requisição
        Map<String, String> rawParams = new HashMap<String, String>();
        Enumeration<?> paramNames = request.getParameterNames();
        while (paramNames.hasMoreElements()) {
            String paramName = (String) paramNames.nextElement();
            String paramValue = request.getParameter(paramName);
            if (paramValue != null) {
                rawParams.put(paramName, paramValue);
            }
        }

        // 2. Coletar parâmetros que possam ter vindo concatenados com & ou ? no pathInfo
        // Ex: /Impre/jasper/vendas/RelatorioVendas&output=pdf&data1=20260904000000...
        String pathInfo = request.getPathInfo();
        if (pathInfo != null && (pathInfo.contains("&") || pathInfo.contains("?"))) {
            int cut = pathInfo.indexOf('&');
            if (cut == -1 || (pathInfo.indexOf('?') != -1 && pathInfo.indexOf('?') < cut)) {
                cut = pathInfo.indexOf('?');
            }
            if (cut != -1 && cut + 1 < pathInfo.length()) {
                String queryStringInPath = pathInfo.substring(cut + 1);
                String[] pairs = queryStringInPath.split("&");
                for (String pair : pairs) {
                    int eq = pair.indexOf('=');
                    if (eq != -1) {
                        String k = pair.substring(0, eq);
                        String v = pair.substring(eq + 1);
                        try {
                            v = java.net.URLDecoder.decode(v, "UTF-8");
                        } catch (Exception e) {
                            try {
                                v = java.net.URLDecoder.decode(v, "ISO-8859-1");
                            } catch (Exception ignored) {}
                        }
                        rawParams.put(k, v);
                    }
                }
            }
        }

        // 3. Converter valores
        for (Map.Entry<String, String> entry : rawParams.entrySet()) {
            String paramName = entry.getKey();
            String paramValue = entry.getValue();

            // Ignorar parâmetros de controle do fluxo
            if (paramName.equalsIgnoreCase("reportUnit") || 
                paramName.equalsIgnoreCase("_flowId") || 
                paramName.equalsIgnoreCase("output") ||
                paramName.equalsIgnoreCase("relatorio") ||
                paramName.equalsIgnoreCase("report") ||
                paramName.equalsIgnoreCase("j_username") ||
                paramName.equalsIgnoreCase("j_password")) {
                continue;
            }

            Class<?> targetType = tiposParametros.get(paramName.toLowerCase());
            Object convertedValue = converterValor(paramValue, targetType);

            params.put(paramName, convertedValue);
            
            // Garantir case exato do Jasper
            if (jrParams != null) {
                for (JRParameter p : jrParams) {
                    if (p.getName().equalsIgnoreCase(paramName)) {
                        params.put(p.getName(), convertedValue);
                    }
                }
            }
        }

        return params;
    }

    private Object converterValor(String valor, Class<?> targetType) {
        if (valor == null) return null;
        String valTrim = valor.trim();
        if (valTrim.isEmpty()) {
            return null;
        }

        if (targetType == null) {
            if (valTrim.length() == 14 && valTrim.matches("\\d{14}")) {
                java.util.Date d = parseData(valTrim);
                if (d != null) return new java.sql.Date(d.getTime());
            } else if (valTrim.length() == 8 && valTrim.matches("\\d{8}")) {
                java.util.Date d = parseData(valTrim);
                if (d != null) return new java.sql.Date(d.getTime());
            } else if (valTrim.length() == 13 && valTrim.matches("\\d{13}")) {
                try { return new java.sql.Date(Long.parseLong(valTrim)); } catch (Exception ignored) {}
            }
            return valTrim;
        }

        if (targetType.equals(String.class)) {
            return valTrim;
        }

        if (targetType.equals(Integer.class) || targetType.equals(int.class)) {
            try { return Integer.valueOf(valTrim); } catch (Exception e) { return null; }
        }

        if (targetType.equals(Long.class) || targetType.equals(long.class)) {
            try { return Long.valueOf(valTrim); } catch (Exception e) { return null; }
        }

        if (targetType.equals(BigDecimal.class)) {
            try { return new BigDecimal(valTrim.replace(',', '.')); } catch (Exception e) { return null; }
        }

        if (targetType.equals(Double.class) || targetType.equals(double.class)) {
            try { return Double.valueOf(valTrim.replace(',', '.')); } catch (Exception e) { return null; }
        }

        if (targetType.equals(Boolean.class) || targetType.equals(boolean.class)) {
            return Boolean.valueOf(valTrim);
        }

        if (java.util.Date.class.isAssignableFrom(targetType)) {
            java.util.Date parsedDate = parseData(valTrim);
            if (parsedDate != null) {
                if (targetType.equals(java.sql.Timestamp.class)) {
                    return new java.sql.Timestamp(parsedDate.getTime());
                }
                // Retorna java.sql.Date (subclasse de java.util.Date aceita pelo Jaybird/Firebird)
                return new java.sql.Date(parsedDate.getTime());
            }
            return null;
        }

        return valTrim;
    }

    private java.util.Date parseData(String str) {
        if (str == null || str.trim().isEmpty()) {
            return null;
        }
        String s = str.trim();
        if (s.length() == 13 && s.matches("\\d{13}")) {
            try {
                return new java.util.Date(Long.parseLong(s));
            } catch (Exception ignored) {}
        }
        String[] formatos = new String[] {
            "yyyyMMddHHmmss",
            "yyyyMMdd",
            "yyyy-MM-dd",
            "dd/MM/yyyy",
            "yyyy-MM-dd HH:mm:ss",
            "dd/MM/yyyy HH:mm:ss",
            "MM/dd/yyyy",
            "yyyy/MM/dd"
        };
        // O JDK 7 ainda considera horário de verão em America/Sao_Paulo (3º domingo de outubro),
        // então 00:00 desse dia "não existe" e o parse estrito falha (data2 virava null).
        // Valida o formato em GMT (sem DST) e converte no fuso local de forma leniente.
        TimeZone gmt = TimeZone.getTimeZone("GMT");
        for (String fmt : formatos) {
            try {
                SimpleDateFormat validador = new SimpleDateFormat(fmt);
                validador.setLenient(false);
                validador.setTimeZone(gmt);
                validador.parse(s);

                SimpleDateFormat sdf = new SimpleDateFormat(fmt);
                sdf.setLenient(true);
                return sdf.parse(s);
            } catch (ParseException e) {
                // Tenta o próximo formato
            }
        }
        return null;
    }

    private Connection obterConexao() {
        Connection conn = null;
        try {
            Class.forName("org.firebirdsql.jdbc.FBDriver");
            conn = DriverManager.getConnection(
                    "jdbc:firebirdsql:" + dbHost + "/3050:C://banco//BD.FDB?defaultResultSetHoldable=True",
                    "sysdba",
                    "masterkey");
            // Relatórios só leem dados: transação somente leitura impede qualquer escrita no banco
            conn.setReadOnly(true);
        } catch (Exception e) {
            System.err.println("Erro ao obter conexao Firebird no JasperServlet: " + e.getMessage());
        }
        return conn;
    }
}
