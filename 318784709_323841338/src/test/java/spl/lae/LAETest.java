package spl.lae;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import parser.ComputationNode;
import java.util.Arrays;

public class LAETest {

    @Test
    public void testWorkerFairness() {
        LinearAlgebraEngine engine = new LinearAlgebraEngine(4);
        
        // יצירת חישוב פשוט כדי להפעיל את הת'רדים
        double[][] data = {{1, 1}, {1, 1}};
        ComputationNode matrixA = new ComputationNode(data);
        ComputationNode matrixB = new ComputationNode(data);
        ComputationNode root = new ComputationNode("+", Arrays.asList(matrixA, matrixB));
        
        engine.run(root);

        String report = engine.getWorkerReport();
        
        // בדיקת הדו"ח
        assertNotNull(report);
        assertTrue(report.contains("Worker ID: 0"));
        assertTrue(report.contains("Worker ID: 1"));
        assertTrue(report.contains("Worker ID: 2"));
        assertTrue(report.contains("Worker ID: 3"));
    }


@Test
public void testFairnessUnderHeavyLoad() {
    int numThreads = 4;
    LinearAlgebraEngine engine = new LinearAlgebraEngine(numThreads);
    
    // 1. יצירת מטריצות גדולות (100x100) כדי לייצר 100 משימות שונות
    int size = 100;
    double[][] dataA = new double[size][size];
    double[][] dataB = new double[size][size];
    for(int i=0; i<size; i++) {
        dataA[i][i] = 1.0; 
        dataB[i][i] = 1.0;
    }
    
    // 2. הרצת כפל מטריצות
    ComputationNode root = new ComputationNode("*", 
        Arrays.asList(new ComputationNode(dataA), new ComputationNode(dataB)));
    engine.run(root);

    // 3. ניתוח הפלט כדי לבדוק עייפות
    String report = engine.getWorkerReport();
    System.out.println("Final Report for Fairness Check:\n" + report);

    // 4. לוגיקת בדיקה: נשלוף את ערכי ה-Fatigue ונבדוק שהם לא 0
    // ושהפער ביניהם הגיוני
    String[] lines = report.split("\n");
    double maxFatigue = 0;
    double minFatigue = Double.MAX_VALUE;

    for (String line : lines) {
        if (line.contains("Fatigue:")) {
            // חילוץ המספר שאחרי המילה Fatigue:
            String fatigueStr = line.split("Fatigue: ")[1].split(" \\|")[0];
            double f = Double.parseDouble(fatigueStr);
            
            assertTrue(f > 0, "Each worker should have some fatigue under heavy load");
            maxFatigue = Math.max(maxFatigue, f);
            minFatigue = Math.min(minFatigue, f);
        }
    }

    // בדיקת הגינות: המקסימום לא צריך להיות גדול מהמינימום ביותר מפי 3 
    // (בהתחשב בזה שמקדמי העייפות נעים בין 0.5 ל-1.5)
    assertTrue(maxFatigue / minFatigue < 3.0, 
        "Fatigue distribution is unfair! Max: " + maxFatigue + ", Min: " + minFatigue);
}
}