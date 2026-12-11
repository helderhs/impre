package util;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.sf.jasperreports.engine.JasperCompileManager;

public class CompilarJrxmls {

    public static void main(String[] args) {
        File baseDir = new File(".").getAbsoluteFile();
        if (baseDir.getName().equals(".")) {
            baseDir = baseDir.getParentFile();
        }

        File jrxmlRoot = new File(baseDir, "jasper");
        File destJasperRoot = new File(baseDir, "WebContent/jasper");
        File tomcatJasperRoot = new File("C:/Tomcat7/webapps/Impre/jasper");

        System.out.println("==================================================");
        System.out.println("Ajustando e Compilando .jrxml da pasta /jasper");
        System.out.println("Origem: " + jrxmlRoot.getAbsolutePath());
        System.out.println("Destino WebContent: " + destJasperRoot.getAbsolutePath());
        System.out.println("==================================================");

        List<File> jrxmlFiles = new ArrayList<File>();
        buscarJrxmls(jrxmlRoot, jrxmlFiles);
        System.out.println("Encontrados " + jrxmlFiles.size() + " arquivos .jrxml.");

        int ajustados = 0;
        int sucesso = 0;
        int erros = 0;

        for (File jrxmlFile : jrxmlFiles) {
            try {
                // 1. Verificar e ajustar caminhos e parâmetros no .jrxml
                boolean modificado = ajustarJrxml(jrxmlFile);
                if (modificado) {
                    ajustados++;
                }

                // 2. Compilar para WebContent/jasper
                String relativePath = jrxmlRoot.toURI().relativize(jrxmlFile.toURI()).getPath();
                String destPath = relativePath.replaceAll("(?i)\\.jrxml$", ".jasper");

                File targetJasper = new File(destJasperRoot, destPath);
                if (!targetJasper.getParentFile().exists()) {
                    targetJasper.getParentFile().mkdirs();
                }

                System.out.print("Compilando [" + relativePath + "] ... ");
                JasperCompileManager.compileReportToFile(jrxmlFile.getAbsolutePath(), targetJasper.getAbsolutePath());
                System.out.println("OK -> " + targetJasper.getName());

                // 3. Sincronizar diretamente para o Tomcat se a pasta existir
                if (tomcatJasperRoot.exists()) {
                    File targetTomcat = new File(tomcatJasperRoot, destPath);
                    if (!targetTomcat.getParentFile().exists()) {
                        targetTomcat.getParentFile().mkdirs();
                    }
                    copiarArquivo(targetJasper, targetTomcat);
                }

                sucesso++;
            } catch (Exception e) {
                System.out.println("ERRO: " + e.getMessage());
                e.printStackTrace();
                erros++;
            }
        }

        System.out.println("==================================================");
        System.out.println("Resumo da Compilacao:");
        System.out.println("Arquivos ajustados: " + ajustados);
        System.out.println("Sucessos:           " + sucesso);
        System.out.println("Erros:              " + erros);
        System.out.println("==================================================");
    }

    private static boolean ajustarJrxml(File file) throws Exception {
        BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(file), "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            sb.append(line).append("\r\n");
        }
        reader.close();

        String original = sb.toString();
        String content = original;

        // 1. Remover caminhos absolutos como "D:\Dropbox\..." ou "/" em defaultValueExpression de SUBREPORT_DIR
        content = content.replaceAll("(?i)<defaultValueExpression><!\\[CDATA\\[\"[a-z]:\\\\.*?\"\\]\\]></defaultValueExpression>",
                "<defaultValueExpression><![CDATA[\"\"]]></defaultValueExpression>");
        content = content.replaceAll("(?i)<defaultValueExpression><!\\[CDATA\\[\"/\"\\]\\]></defaultValueExpression>",
                "<defaultValueExpression><![CDATA[\"\"]]></defaultValueExpression>");

        // 2. Assegurar que <subreport> repasse SUBREPORT_DIR
        // Procura blocos <subreport>...</subreport>
        Pattern subreportPattern = Pattern.compile("(?s)<subreport>.*?</subreport>");
        Matcher matcher = subreportPattern.matcher(content);
        StringBuffer newContent = new StringBuffer();
        while (matcher.find()) {
            String block = matcher.group();
            if (!block.contains("name=\"SUBREPORT_DIR\"")) {
                // Inserir subreportParameter SUBREPORT_DIR antes de outros parâmetros ou connectionExpression
                String paramToInsert = "\r\n\t\t\t\t<subreportParameter name=\"SUBREPORT_DIR\">\r\n"
                        + "\t\t\t\t\t<subreportParameterExpression><![CDATA[$P{SUBREPORT_DIR}]]></subreportParameterExpression>\r\n"
                        + "\t\t\t\t</subreportParameter>";

                String quotedParam = Matcher.quoteReplacement(paramToInsert);
                if (block.contains("<subreportParameter")) {
                    block = block.replaceFirst("<subreportParameter", quotedParam + "\r\n\t\t\t\t<subreportParameter");
                } else if (block.contains("<connectionExpression")) {
                    block = block.replaceFirst("<connectionExpression", quotedParam + "\r\n\t\t\t\t<connectionExpression");
                } else if (block.contains("<subreportExpression")) {
                    block = block.replaceFirst("<subreportExpression", quotedParam + "\r\n\t\t\t\t<subreportExpression");
                }
            }
            matcher.appendReplacement(newContent, Matcher.quoteReplacement(block));
        }
        matcher.appendTail(newContent);
        content = newContent.toString();

        // 3. Se o arquivo agora contém $P{SUBREPORT_DIR}, garantir que ele tenha o parâmetro declarado
        if (content.contains("$P{SUBREPORT_DIR}") && !content.contains("name=\"SUBREPORT_DIR\"")) {
            int idx = content.indexOf("<queryString");
            if (idx == -1) idx = content.indexOf("<field");
            if (idx == -1) idx = content.indexOf("<background");
            if (idx != -1) {
                String paramDef = "\t<parameter name=\"SUBREPORT_DIR\" class=\"java.lang.String\" isForPrompting=\"false\">\r\n"
                        + "\t\t<defaultValueExpression><![CDATA[\"\"]]></defaultValueExpression>\r\n"
                        + "\t</parameter>\r\n";
                content = content.substring(0, idx) + paramDef + content.substring(idx);
            }
        }

        if (!content.equals(original)) {
            PrintWriter writer = new PrintWriter(new OutputStreamWriter(new FileOutputStream(file), "UTF-8"));
            writer.print(content);
            writer.flush();
            writer.close();
            return true;
        }

        return false;
    }

    private static void buscarJrxmls(File dir, List<File> lista) {
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File f : files) {
            if (f.isDirectory()) {
                buscarJrxmls(f, lista);
            } else if (f.getName().toLowerCase().endsWith(".jrxml")) {
                lista.add(f);
            }
        }
    }

    private static void copiarArquivo(File source, File dest) {
        try {
            java.io.FileInputStream in = new java.io.FileInputStream(source);
            java.io.FileOutputStream out = new java.io.FileOutputStream(dest);
            byte[] buf = new byte[8192];
            int len;
            while ((len = in.read(buf)) > 0) {
                out.write(buf, 0, len);
            }
            in.close();
            out.close();
        } catch (Exception ignored) {
        }
    }
}
