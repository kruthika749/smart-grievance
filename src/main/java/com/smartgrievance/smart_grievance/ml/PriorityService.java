
package com.smartgrievance.smart_grievance.ml;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;

import org.tribuo.Example;
import org.tribuo.Model;
import org.tribuo.Prediction;
import org.tribuo.classification.Label;
import org.tribuo.classification.LabelFactory;

import org.tribuo.data.columnar.FieldProcessor;
import org.tribuo.data.columnar.RowProcessor;
import org.tribuo.data.columnar.processors.field.TextFieldProcessor;
import org.tribuo.data.columnar.processors.response.FieldResponseProcessor;

import org.tribuo.data.text.impl.TokenPipeline;
import org.tribuo.util.tokens.impl.BreakIteratorTokenizer;

@Service
public class PriorityService {

    private final Model<Label> model;
    private final RowProcessor<Label> rowProcessor;

    // Constructor: Load the trained Priority ML model
    public PriorityService() throws Exception {

        Path modelPath = Paths.get(
                "src/main/resources/ml/priority-model-candidate.tribuo");

        Model<?> loadedModel =
                Model.deserializeFromFile(modelPath);

        model = loadedModel.castModel(Label.class);

        // Text preprocessing pipeline
        TokenPipeline textPipeline = new TokenPipeline(
                new BreakIteratorTokenizer(Locale.US),
                2,
                true
        );

        ArrayList<FieldProcessor> fieldProcessors =
                new ArrayList<>();

        fieldProcessors.add(
                new TextFieldProcessor(
                        "grievance_text",
                        textPipeline
                )
        );

        // Response processor
        FieldResponseProcessor<Label> responseProcessor =
                new FieldResponseProcessor<>(
                        "priority",
                        "UNKNOWN",
                        new LabelFactory()
                );

        rowProcessor = new RowProcessor.Builder<Label>()
                .setFieldProcessors(fieldProcessors)
                .build(responseProcessor);

        System.out.println(
                "Candidate Priority ML Model Loaded Successfully!"
        );
    }

    // Main priority prediction method
    public String predictPriority(String grievanceText) {

        if (grievanceText == null ||
                grievanceText.isBlank()) {

            return "MEDIUM";
        }

        // Step 1: Check for immediate safety risks
        if (isImmediateSafetyRisk(grievanceText)) {
            return "CRITICAL";
        }

        // Step 2: Use the trained ML model
        try {

            Map<String, String> row = new HashMap<>();

            row.put("grievance_text", grievanceText);

            Optional<Example<Label>> example =
                    rowProcessor.generateExample(row, false);

            if (example.isEmpty()) {
                return "MEDIUM";
            }

            Prediction<Label> prediction =
                    model.predict(example.get());

            String predicted =
                    prediction.getOutput().getLabel();

            if (predicted == null ||
                    predicted.isBlank() ||
                    predicted.equalsIgnoreCase("UNKNOWN")) {

                return "MEDIUM";
            }

            return predicted.toUpperCase(Locale.ROOT);

        } catch (Exception e) {

            System.err.println(
                    "Priority ML prediction failed: "
                            + e.getMessage()
            );

            return "MEDIUM";
        }
    }

    // Emergency safety detection
    private boolean isImmediateSafetyRisk(String text) {

        String input = text.toLowerCase(Locale.ROOT);

        String[] emergencyKeywords = {

                "life threatening",
                "immediate danger",
                "exposed live wire",
                "live electric wire",
                "electric shock",
                "electrocution",
                "major fire",
                "fire outbreak",
                "gas leak",
                "building collapse",
                "building is collapsing",
                "severe injury",
                "person trapped",
                "drowning",
                "active violence"
        };

        for (String keyword : emergencyKeywords) {

            if (input.contains(keyword)) {
                return true;
            }
        }

        return false;
    }

    // Explain why a particular priority was assigned
    public String explainPriority(String grievanceText) {

        if (grievanceText == null ||
                grievanceText.isBlank()) {

            return "No grievance description was provided. "
                    + "Default MEDIUM priority assigned.";
        }

        if (isImmediateSafetyRisk(grievanceText)) {

            return "Emergency safety-related keywords were "
                    + "detected. CRITICAL priority assigned "
                    + "for urgent human review.";
        }

        return "The trained Tribuo machine-learning model "
                + "analysed the grievance text and predicted "
                + "its priority. Please verify the result, "
                + "especially for emergencies and "
                + "safety-related complaints.";
    }
}
