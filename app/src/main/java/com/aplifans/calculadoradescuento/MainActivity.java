package com.aplifans.calculadoradescuento;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(8, 10, 12);
    private static final int PANEL = Color.rgb(19, 23, 27);
    private static final int GREEN = Color.rgb(39, 190, 112);
    private static final int WHITE = Color.rgb(244, 247, 245);
    private static final int MUTED = Color.rgb(153, 163, 158);

    private double selectedPercentage = -1;
    private final ArrayList<Button> percentageButtons = new ArrayList<>();
    private Button customPercentageButton;
    private EditText amountInput;
    private EditText quantityInput;
    private LinearLayout totalSummary;
    private TextView grossTotalView, discountTotalView, netTotalView;
    private LinearLayout historyContainer;
    private TextView emptyHistory;
    private TextView latestResult;
    private final ArrayList<Calculation> history = new ArrayList<>();
    private DecimalFormat formatter;

    private static class Calculation {
        double amount;
        double percentage;
        double discount;
        double result;
        int quantity;

        Calculation(double amount, double percentage, int quantity) {
            this.amount = amount; this.percentage = percentage; this.quantity = quantity;
            this.discount = amount * percentage / 100.0;
            this.result = amount - discount;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Window window = getWindow();
        window.setStatusBarColor(BG);
        window.setNavigationBarColor(BG);
        window.getDecorView().setSystemUiVisibility(0);

        DecimalFormatSymbols symbols = new DecimalFormatSymbols(new Locale("es", "AR"));
        symbols.setGroupingSeparator('.');
        symbols.setDecimalSeparator(',');
        formatter = new DecimalFormat("#,##0.##", symbols);
        formatter.setMaximumFractionDigits(2);

        buildScreen();
        loadHistory();
        renderHistory();
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(20), dp(48), dp(20), dp(12));

        TextView title = text("Calculadora", 27, WHITE, true);
        root.addView(title);
        TextView subtitle = text("DESCUENTO POR PORCENTAJE", 11, MUTED, true);
        subtitle.setLetterSpacing(0.10f);
        LinearLayout.LayoutParams subParams = params(-2, -2);
        subParams.topMargin = dp(4);
        subParams.bottomMargin = dp(22);
        root.addView(subtitle, subParams);

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);

        Button reset = button("🧹", PANEL, WHITE);
        reset.setTextSize(21);
        reset.setContentDescription("Reiniciar");
        reset.setOnClickListener(v -> resetAll());
        topRow.addView(reset, new LinearLayout.LayoutParams(dp(48), dp(52)));

        LinearLayout percentWrap = new LinearLayout(this);
        percentWrap.setOrientation(LinearLayout.VERTICAL);
        percentWrap.setPadding(dp(8), dp(5), dp(4), dp(3));
        percentWrap.setBackground(roundRect(PANEL, 12, 0));
        TextView percentLabel = text("PORCENTAJE", 9, MUTED, true);
        percentWrap.addView(percentLabel);
        LinearLayout percentRow = new LinearLayout(this);
        percentRow.setGravity(Gravity.CENTER_VERTICAL);
        String[] presets = {"5%", "10%", "15%", "25%"};
        for (String preset : presets) {
            double value = Double.parseDouble(preset.replace("%", ""));
            Button presetButton = button(preset, PANEL, WHITE);
            presetButton.setTextSize(14);
            LinearLayout.LayoutParams presetParams = new LinearLayout.LayoutParams(0, dp(38), 1);
            presetParams.setMargins(dp(2), 0, dp(2), 0);
            percentRow.addView(presetButton, presetParams);
            presetButton.setTag(value);
            presetButton.setOnClickListener(v -> selectPercentage(value));
            percentageButtons.add(presetButton);
        }
        customPercentageButton = button("?%", PANEL, WHITE);
        customPercentageButton.setTextSize(14);
        customPercentageButton.setOnClickListener(v -> showCustomPercentageDialog());
        LinearLayout.LayoutParams customParams = new LinearLayout.LayoutParams(0, dp(38), 1);
        customParams.setMargins(dp(2), 0, dp(2), 0);
        percentRow.addView(customPercentageButton, customParams);
        percentWrap.addView(percentRow);
        LinearLayout.LayoutParams percentParams = new LinearLayout.LayoutParams(0, dp(62), 1);
        percentParams.leftMargin = dp(8);
        topRow.addView(percentWrap, percentParams);
        root.addView(topRow);

        TextView amountLabel = text("VALOR A DESCONTAR", 11, MUTED, true);
        LinearLayout.LayoutParams labelParams = params(-2, -2);
        labelParams.topMargin = dp(26);
        labelParams.bottomMargin = dp(9);
        root.addView(amountLabel, labelParams);

        LinearLayout amountRow = new LinearLayout(this);
        amountRow.setOrientation(LinearLayout.HORIZONTAL);
        amountInput = input("Ingresá un importe", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        amountInput.setSingleLine(true);
        amountRow.addView(amountInput, new LinearLayout.LayoutParams(0, dp(54), 1));
        LinearLayout unitWrap = new LinearLayout(this);
        unitWrap.setOrientation(LinearLayout.VERTICAL);
        unitWrap.setGravity(Gravity.CENTER_HORIZONTAL);
        TextView unitLabel = text("UNIDADES", 9, MUTED, true);
        unitWrap.addView(unitLabel);
        quantityInput = input("Unid.", InputType.TYPE_CLASS_NUMBER);
        quantityInput.setText("1");
        LinearLayout.LayoutParams qParams = new LinearLayout.LayoutParams(dp(72), dp(42));
        unitWrap.addView(quantityInput, qParams);
        LinearLayout.LayoutParams unitParams = new LinearLayout.LayoutParams(dp(72), dp(54));
        unitParams.leftMargin = dp(7);
        amountRow.addView(unitWrap, unitParams);
        Button add = button("CALCULAR  +", GREEN, Color.BLACK);
        add.setOnClickListener(v -> calculate());
        LinearLayout.LayoutParams addParams = new LinearLayout.LayoutParams(dp(105), dp(54));
        addParams.leftMargin = dp(9);
        amountRow.addView(add, addParams);
        root.addView(amountRow);

        LinearLayout resultPanel = new LinearLayout(this);
        resultPanel.setOrientation(LinearLayout.VERTICAL);
        resultPanel.setPadding(dp(16), dp(15), dp(16), dp(15));
        resultPanel.setBackground(roundRect(Color.rgb(16, 35, 26), 14, GREEN));
        LinearLayout.LayoutParams resultParams = params(-1, -2);
        resultParams.topMargin = dp(18);
        root.addView(resultPanel, resultParams);
        totalSummary = new LinearLayout(this);
        totalSummary.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams sumParams = params(-1, -2);
        sumParams.topMargin = dp(12);
        root.addView(totalSummary, sumParams);
        grossTotalView = totalCard("Suma sin %");
        discountTotalView = totalCard("Total %");
        netTotalView = totalCard("Suma con %");
        totalSummary.addView(grossTotalView, weightedTotalParams());
        totalSummary.addView(discountTotalView, weightedTotalParams());
        totalSummary.addView(netTotalView, weightedTotalParams());

        TextView resultLabel = text("ÚLTIMO RESULTADO VALOR", 10, MUTED, true);
        resultPanel.addView(resultLabel);
        latestResult = text("—", 29, GREEN, true);
        LinearLayout.LayoutParams latestParams = params(-1, -2);
        latestParams.topMargin = dp(4);
        resultPanel.addView(latestResult, latestParams);

        LinearLayout historyHeader = new LinearLayout(this);
        historyHeader.setGravity(Gravity.CENTER_VERTICAL);
        TextView historyTitle = text("Historial", 20, WHITE, true);
        historyHeader.addView(historyTitle, new LinearLayout.LayoutParams(0, -2, 1));
        TextView historyHint = text("MÁS RECIENTES PRIMERO", 9, MUTED, true);
        historyHeader.addView(historyHint);
        LinearLayout.LayoutParams headerParams = params(-1, -2);
        headerParams.topMargin = dp(25);
        headerParams.bottomMargin = dp(12);
        root.addView(historyHeader, headerParams);

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        historyContainer = new LinearLayout(this);
        historyContainer.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(historyContainer, new ScrollView.LayoutParams(-1, -2));
        root.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        emptyHistory = text("Todavía no hay cálculos.\nIngresá un importe para comenzar.", 14, MUTED, false);
        emptyHistory.setGravity(Gravity.CENTER);
        emptyHistory.setPadding(dp(12), dp(35), dp(12), dp(35));
        historyContainer.addView(emptyHistory);

        setContentView(root);
    }

    private void calculate() {
        if (selectedPercentage < 0) {
            Toast.makeText(this, "Elegí un porcentaje", Toast.LENGTH_SHORT).show();
            return;
        }
        String amountText = amountInput.getText().toString().trim().replace(",", ".");
        String qText = quantityInput.getText().toString().trim();
        if (amountText.isEmpty()) {
            amountInput.setError("Ingresá un importe");
            return;
        }
        try {
            double percent = selectedPercentage;
            double amount = Double.parseDouble(amountText);
            int quantity = qText.isEmpty() ? 1 : Integer.parseInt(qText);
            if (quantity < 1) { quantityInput.setError("Mínimo 1 unidad"); return; }
            if (percent < 0 || percent > 100) {
                Toast.makeText(this, "Usá un porcentaje entre 0 y 100", Toast.LENGTH_SHORT).show();
                return;
            }
            if (amount <= 0 || Double.isInfinite(amount) || Double.isNaN(amount)) {
                amountInput.setError("El importe debe ser mayor a cero");
                return;
            }
            Calculation calculation = new Calculation(amount, percent, quantity);
            history.add(0, calculation);
            latestResult.setText("$" + format(calculation.result));
            amountInput.setText("");
            quantityInput.setText("1");
            saveHistory();
            renderHistory();
        } catch (NumberFormatException ex) {
            Toast.makeText(this, "Revisá los valores ingresados", Toast.LENGTH_SHORT).show();
        }
    }

    private void renderHistory() {
        historyContainer.removeAllViews();
        if (history.isEmpty()) {
            historyContainer.addView(emptyHistory);
            latestResult.setText("—");
            grossTotalView.setText("Suma sin %\n$0");
            discountTotalView.setText("Total %\n$0");
            netTotalView.setText("Suma con %\n$0");
            return;
        }
        double gross = 0, discounts = 0, net = 0;
        for (Calculation item : history) {
            gross += item.amount * item.quantity; discounts += item.discount * item.quantity; net += item.result * item.quantity;
            LinearLayout card = new LinearLayout(this);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(dp(14), dp(12), dp(14), dp(12));
            card.setBackground(roundRect(PANEL, 12, 0));
            LinearLayout.LayoutParams cardParams = params(-1, -2);
            cardParams.bottomMargin = dp(9);
            historyContainer.addView(card, cardParams);

            LinearLayout line = new LinearLayout(this);
            line.setGravity(Gravity.CENTER_VERTICAL);
            TextView amount = text("$" + format(item.amount) + " (" + item.quantity + " un.)", 14, WHITE, true);
            line.addView(amount, new LinearLayout.LayoutParams(0, -2, 1));
            TextView pct = text(format(item.percentage) + "%  ·  -$" + format(item.discount), 12, GREEN, true);
            line.addView(pct);
            card.addView(line);

            String totalText = "Total con %: $" + format(item.result);
            if (item.quantity > 1) {
                totalText += "  (" + item.quantity + " un.: $" + format(item.result * item.quantity) + ")";
            }
            TextView finalValue = text(totalText, 16, GREEN, true);
            LinearLayout.LayoutParams finalParams = params(-1, -2);
            finalParams.topMargin = dp(5);
            card.addView(finalValue, finalParams);
        }
        grossTotalView.setText("Suma sin %\n$" + format(gross));
        discountTotalView.setText("Total %\n$" + format(discounts));
        netTotalView.setText("Suma con %\n$" + format(net));
    }

    private void resetAll() {
        selectedPercentage = -1;
        updatePercentageButtons();
        amountInput.setText("");
        history.clear();
        quantityInput.setText("1");
        latestResult.setText("—");
        saveHistory();
        renderHistory();
        Toast.makeText(this, "Todo fue reiniciado", Toast.LENGTH_SHORT).show();
    }

    private void saveHistory() {
        JSONArray array = new JSONArray();
        for (Calculation item : history) {
            JSONObject object = new JSONObject();
            try {
                object.put("amount", item.amount);
                object.put("percentage", item.percentage);
                object.put("quantity", item.quantity);
                array.put(object);
            } catch (Exception ignored) { }
        }
        getSharedPreferences("calculator", MODE_PRIVATE).edit()
                .putString("history", array.toString())
                .putString("percentage", selectedPercentage < 0 ? "" : String.valueOf(selectedPercentage))
                .apply();
    }

    private void loadHistory() {
        android.content.SharedPreferences prefs = getSharedPreferences("calculator", MODE_PRIVATE);
        String savedPercentage = prefs.getString("percentage", "");
        if (!savedPercentage.isEmpty()) {
            try { selectedPercentage = Double.parseDouble(savedPercentage); } catch (NumberFormatException ignored) { selectedPercentage = -1; }
        }
        updatePercentageButtons();
        try {
            JSONArray array = new JSONArray(prefs.getString("history", "[]"));
            for (int i = 0; i < array.length(); i++) {
                JSONObject object = array.getJSONObject(i);
                history.add(0, new Calculation(object.getDouble("amount"), object.getDouble("percentage"), object.optInt("quantity", 1)));
            }
            if (!history.isEmpty()) latestResult.setText("$" + format(history.get(0).result));
        } catch (Exception ignored) { }
    }


    private void selectPercentage(double value) {
        selectedPercentage = value;
        updatePercentageButtons();
        saveHistory();
    }

    private void updatePercentageButtons() {
        for (Button b : percentageButtons) {
            double value = (double) b.getTag();
            boolean selected = Math.abs(selectedPercentage - value) < 0.0001;
            b.setBackground(roundRect(selected ? GREEN : PANEL, 9, selected ? GREEN : 0));
            b.setTextColor(selected ? Color.BLACK : WHITE);
        }
        boolean customSelected = selectedPercentage >= 0
                && Math.abs(selectedPercentage - 5) > 0.0001
                && Math.abs(selectedPercentage - 10) > 0.0001
                && Math.abs(selectedPercentage - 15) > 0.0001
                && Math.abs(selectedPercentage - 25) > 0.0001;
        if (customPercentageButton != null) {
            customPercentageButton.setBackground(roundRect(customSelected ? GREEN : PANEL, 9, customSelected ? GREEN : 0));
            customPercentageButton.setTextColor(customSelected ? Color.BLACK : WHITE);
        }
    }

    private void showCustomPercentageDialog() {
        EditText customInput = input("Porcentaje", InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        customInput.setText(selectedPercentage >= 0 ? format(selectedPercentage) : "");
        customInput.setSelection(customInput.getText().length());
        LinearLayout wrap = new LinearLayout(this);
        wrap.setPadding(dp(20), dp(8), dp(20), 0);
        wrap.addView(customInput, new LinearLayout.LayoutParams(-1, dp(52)));
        new AlertDialog.Builder(this)
                .setTitle("Porcentaje personalizado")
                .setView(wrap)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Aceptar", (dialog, which) -> {
                    String valueText = customInput.getText().toString().trim().replace(",", ".");
                    try {
                        double value = Double.parseDouble(valueText);
                        if (value < 0 || value > 100 || Double.isNaN(value) || Double.isInfinite(value)) {
                            Toast.makeText(this, "Ingresá un valor entre 0 y 100", Toast.LENGTH_SHORT).show();
                        } else {
                            selectPercentage(value);
                        }
                    } catch (NumberFormatException ex) {
                        Toast.makeText(this, "Ingresá un porcentaje válido", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private TextView totalCard(String label) {
        TextView view = text(label + "\n$0", 12, WHITE, true);
        view.setGravity(Gravity.CENTER);
        view.setPadding(dp(3), dp(12), dp(3), dp(12));
        view.setBackground(roundRect(PANEL, 10, GREEN));
        return view;
    }

    private LinearLayout.LayoutParams weightedTotalParams() {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, -2, 1);
        p.setMargins(dp(3), 0, dp(3), 0);
        return p;
    }

    private String format(double value) {
        return formatter.format(value);
    }

    private EditText input(String hint, int inputType) {
        EditText edit = new EditText(this);
        edit.setSingleLine(true);
        edit.setTextColor(WHITE);
        edit.setHintTextColor(MUTED);
        edit.setHint(hint);
        edit.setTextSize(16);
        edit.setInputType(inputType);
        edit.setPadding(dp(13), 0, dp(10), 0);
        edit.setBackground(roundRect(PANEL, 12, 0));
        return edit;
    }

    private Button button(String label, int background, int foreground) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(12);
        button.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        button.setTextColor(foreground);
        button.setAllCaps(false);
        button.setPadding(dp(7), 0, dp(7), 0);
        button.setBackground(roundRect(background, 12, 0));
        return button;
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private GradientDrawable roundRect(int color, int radius, int stroke) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        if (stroke != 0) drawable.setStroke(dp(1), stroke);
        return drawable;
    }

    private LinearLayout.LayoutParams params(int width, int height) {
        return new LinearLayout.LayoutParams(width, height);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
