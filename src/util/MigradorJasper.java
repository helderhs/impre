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

import net.sf.jasperreports.engine.JasperCompileManager;

public class MigradorJasper {

    public static void main(String[] args) {
        File baseDir = new File(".").getAbsoluteFile();
        if (baseDir.getName().equals(".")) {
            baseDir = baseDir.getParentFile();
        }

        File implantarDir = new File(baseDir, "implantar/resources/lojasbb");
        File destJrxmlRoot = new File(baseDir, "jasper");
        File destJasperRoot = new File(baseDir, "WebContent/jasper");

        System.out.println("==================================================");
        System.out.println("Iniciando Migração de Relatórios do JasperServer");
        System.out.println("Origem: " + implantarDir.getAbsolutePath());
        System.out.println("Destino JRXML: " + destJrxmlRoot.getAbsolutePath());
        System.out.println("Destino JASPER: " + destJasperRoot.getAbsolutePath());
        System.out.println("==================================================");

        if (!implantarDir.exists()) {
            System.err.println("Diretório de origem não encontrado: " + implantarDir.getAbsolutePath());
            return;
        }

        List<File> dataFiles = new ArrayList<File>();
        buscarArquivosData(implantarDir, dataFiles);
        System.out.println("Total de arquivos .data encontrados: " + dataFiles.size());

        int sucesso = 0;
        int erros = 0;

        for (File dataFile : dataFiles) {
            try {
                // Descobrir o módulo (pasta relativa a implantar/resources/lojasbb)
                String relativePath = getRelativePath(implantarDir, dataFile);
                // Ex: auditoria/auditoriaVendas_files/auditoriaVendas_.data
                String[] parts = relativePath.replace('\\', '/').split("/");
                String modulo = parts[0];

                String nomeFinalJrxml = extrairNomeJrxml(dataFile.getName());
                if (nomeFinalJrxml == null) {
                    continue;
                }

                File moduloJrxmlDir = new File(destJrxmlRoot, modulo);
                if (!moduloJrxmlDir.exists()) {
                    moduloJrxmlDir.mkdirs();
                }

                File moduloJasperDir = new File(destJasperRoot, modulo);
                if (!moduloJasperDir.exists()) {
                    moduloJasperDir.mkdirs();
                }

                File arquivoJrxml = new File(moduloJrxmlDir, nomeFinalJrxml);
                File arquivoJasper = new File(moduloJasperDir, nomeFinalJrxml.replaceAll("(?i)\\.jrxml$", ".jasper"));

                // 1. Converter conteúdo do .data para .jrxml e ajustar referências repo:
                processarEGravarJrxml(dataFile, arquivoJrxml);

                // 2. Compilar com JasperCompileManager
                System.out.print("Compilando [" + modulo + "/" + nomeFinalJrxml + "] ... ");
                JasperCompileManager.compileReportToFile(arquivoJrxml.getAbsolutePath(), arquivoJasper.getAbsolutePath());
                System.out.println("OK! -> " + arquivoJasper.getName());
                sucesso++;
            } catch (Exception e) {
                System.out.println("ERRO: " + e.getMessage());
                erros++;
            }
        }

        System.out.println("==================================================");
        System.out.println("Resumo da Migração:");
        System.out.println("Sucessos: " + sucesso);
        System.out.println("Erros:    " + erros);
        System.out.println("==================================================");
    }

    private static void buscarArquivosData(File dir, List<File> lista) {
        File[] files = dir.listFiles();
        if (files == null) return;
        for (File f : files) {
            if (f.isDirectory()) {
                buscarArquivosData(f, lista);
            } else if (f.getName().toLowerCase().endsWith(".data")) {
                lista.add(f);
            }
        }
    }

    private static String getRelativePath(File base, File child) {
        return base.toURI().relativize(child.toURI()).getPath();
    }

    private static String extrairNomeJrxml(String nomeArquivo) {
        // fechamentocx_.data -> fechamentocx.jrxml
        // fechamentocx_subreport1.jrxml.data -> fechamentocx_subreport1.jrxml
        // RelatorioVendas_subreport1.jasper.data -> RelatorioVendas_subreport1.jrxml
        String lower = nomeArquivo.toLowerCase();
        if (lower.endsWith("_.data")) {
            return nomeArquivo.substring(0, nomeArquivo.length() - 6) + ".jrxml";
        } else if (lower.endsWith(".jrxml.data")) {
            return nomeArquivo.substring(0, nomeArquivo.length() - 5);
        } else if (lower.endsWith(".jasper.data")) {
            return nomeArquivo.substring(0, nomeArquivo.length() - 12) + ".jrxml";
        } else if (lower.endsWith(".data")) {
            return nomeArquivo.substring(0, nomeArquivo.length() - 5) + ".jrxml";
        }
        return null;
    }

    private static void processarEGravarJrxml(File origemData, File destinoJrxml) throws Exception {
        BufferedReader reader = new BufferedReader(new InputStreamReader(new FileInputStream(origemData), "UTF-8"));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) {
            // Ajustar subreportExpression do JasperServer:
            // "repo:nome.jrxml" -> $P{SUBREPORT_DIR} + "nome.jasper"
            // "repo:nome.jasper" -> $P{SUBREPORT_DIR} + "nome.jasper"
            if (line.contains("repo:")) {
                line = line.replaceAll("\"repo:([^\"\\r\\n]+?)\\.jrxml\"", "\\$P{SUBREPORT_DIR} + \"$1.jasper\"");
                line = line.replaceAll("\"repo:([^\"\\r\\n]+?)\\.jasper\"", "\\$P{SUBREPORT_DIR} + \"$1.jasper\"");
                line = line.replaceAll("\"repo:([^\"\\r\\n]+?)\"", "\\$P{SUBREPORT_DIR} + \"$1.jasper\"");
            }
            sb.append(line).append("\r\n");
        }
        reader.close();

        String content = sb.toString();
        // Se usar $P{SUBREPORT_DIR} mas não tiver o parâmetro declarado, adiciona a declaração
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

        // Salvar destino
        PrintWriter writer = new PrintWriter(new OutputStreamWriter(new FileOutputStream(destinoJrxml), "UTF-8"));
        writer.print(content);
        writer.flush();
        writer.close();
    }
}
