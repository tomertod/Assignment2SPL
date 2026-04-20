package spl.lae;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import parser.ComputationNode;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import scheduling.TiredExecutor; 
import spl.lae.LinearAlgebraEngine;

public class Main {
    public static void main(String[] args) {
        if (args.length < 3) {
            System.err.println("Usage: java -jar lga.jar <threads> <input> <output>");
            return;
        }

        int numThreads = Integer.parseInt(args[0]);
        String inputPath = args[1];
        String outputPath = args[2];

        TiredExecutor executor = new TiredExecutor(numThreads);
        ObjectMapper mapper = new ObjectMapper();

        try {
            JsonNode rawJson = mapper.readTree(new File(inputPath));
            ComputationNode root = parseJsonToNode(rawJson);

            root.associativeNesting();

            LinearAlgebraEngine lae = new LinearAlgebraEngine(numThreads);
            double[][] resultMatrix = lae.run(root).getMatrix();

            // System.out.println(lae.getWorkerReport());

            mapper.writeValue(new File(outputPath), new ResultWrapper(resultMatrix));
            System.out.println("Computation finished successfully!");

        } catch (Exception e) {
            try {
                mapper.writeValue(new File(outputPath), new ErrorWrapper(e.getMessage()));
            } catch (IOException ioEx) {
                ioEx.printStackTrace();
            }
        } finally {
    try {
        if (executor != null) {
            executor.shutdown();
        }
    } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        System.err.println("Shutdown was interrupted: " + e.getMessage());
    }
}
    }
    private static ComputationNode parseJsonToNode(JsonNode node) {
        if (node.isArray()) {
            double[][] matrix = new ObjectMapper().convertValue(node, double[][].class);
            return new ComputationNode(matrix);
        } else {
            String op = node.get("operator").asText();
            List<ComputationNode> children = new ArrayList<>();
            for (JsonNode childJson : node.get("operands")) {
                children.add(parseJsonToNode(childJson));
            }
            return new ComputationNode(op, children);
        }
    }
    static class ResultWrapper {
        public double[][] result;
        public ResultWrapper(double[][] r) { this.result = r; }
    }

    static class ErrorWrapper {
        public String error;
        public ErrorWrapper(String e) { this.error = e; }
    }
}