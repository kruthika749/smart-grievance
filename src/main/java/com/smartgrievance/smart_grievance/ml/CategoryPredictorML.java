
package com.smartgrievance.smart_grievance.ml;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;

import org.tribuo.Example;
import org.tribuo.Model;
import org.tribuo.MutableDataset;
import org.tribuo.Prediction;
import org.tribuo.classification.Label;
import org.tribuo.classification.LabelFactory;
import org.tribuo.data.columnar.FieldProcessor;
import org.tribuo.data.columnar.RowProcessor;
import org.tribuo.data.columnar.processors.field.TextFieldProcessor;
import org.tribuo.data.columnar.processors.response.FieldResponseProcessor;
import org.tribuo.data.csv.CSVDataSource;
import org.tribuo.data.text.impl.TokenPipeline;
import org.tribuo.util.tokens.impl.BreakIteratorTokenizer;

public class CategoryPredictorML {

    public static void main(String[] args) throws Exception {

        System.out.println("========================================");
        System.out.println(" SMART GRIEVANCE CATEGORY PREDICTION");
        System.out.println("========================================");

        // Load the candidate category model
        Path modelPath = Paths.get(
                "smart-grievance/src/main/resources/ml/category-model-candidate.tribuo");

        if (!Files.exists(modelPath)) {
            throw new IllegalStateException(
                    "Category model not found: "
                            + modelPath.toAbsolutePath());
        }

        Model<?> loadedModel =
                Model.deserializeFromFile(modelPath);

        Model<Label> model =
                loadedModel.castModel(Label.class);

        System.out.println("Category model loaded successfully!");

        // Same text processing used during training
        TokenPipeline textPipeline =
                new TokenPipeline(
                        new BreakIteratorTokenizer(Locale.US),
                        2,
                        true);

        ArrayList<FieldProcessor> fieldProcessors =
                new ArrayList<>();

        fieldProcessors.add(
                new TextFieldProcessor(
                        "grievance_text",
                        textPipeline));

        FieldResponseProcessor<Label> responseProcessor =
                new FieldResponseProcessor<>(
                        "category",
                        "UNKNOWN",
                        new LabelFactory());

        RowProcessor<Label> rowProcessor =
                new RowProcessor.Builder<Label>()
                        .setFieldProcessors(fieldProcessors)
                        .build(responseProcessor);

        // Load test complaints
        Path testPath = Paths.get(
                "smart-grievance/src/main/resources/ml/dataset_working/prediction_test.csv");

        if (!Files.exists(testPath)) {
            throw new IllegalStateException(
                    "Prediction CSV not found: "
                            + testPath.toAbsolutePath());
        }

        CSVDataSource<Label> csvSource =
                new CSVDataSource<>(
                        testPath,
                        rowProcessor,
                        true);

        MutableDataset<Label> testData =
                new MutableDataset<>(csvSource);

        System.out.println(
                "Test complaints loaded: " + testData.size());

        System.out.println();
        System.out.println("========================================");
        System.out.println(" CATEGORY PREDICTION RESULTS");
        System.out.println("========================================");

        int count = 1;

        for (Example<Label> example : testData) {

            Prediction<Label> prediction =
                    model.predict(example);

            System.out.println();
            System.out.println("Test " + count);

            System.out.println(
                    "Predicted Category: "
                            + prediction.getOutput().getLabel());

            System.out.println("Model output scores:");

            for (Map.Entry<String, Label> entry :
                    prediction.getOutputScores().entrySet()) {

                System.out.println(
                        entry.getKey() + " : " + entry.getValue());
            }

            count++;
        }

        System.out.println();
        System.out.println("========================================");
        System.out.println(" CATEGORY PREDICTION COMPLETED");
        System.out.println("========================================");
    }
}
