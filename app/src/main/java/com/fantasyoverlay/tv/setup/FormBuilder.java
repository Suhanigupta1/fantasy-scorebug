package com.fantasyoverlay.tv.setup;

import android.content.Context;
import android.text.InputType;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import com.fantasyoverlay.tv.R;

import java.util.List;

/** Builds the setup screen's sections, buttons, inputs and pickers in code. */
public final class FormBuilder {

    /** Called when the user picks an option. */
    public interface OnChoice {
        void chosen(int index);
    }

    private final Context context;
    private final LinearLayout root;

    public FormBuilder(Context context, LinearLayout root) {
        this.context = context;
        this.root = root;
    }

    public TextView heading(CharSequence text, float sp, int colorRes) {
        TextView view = text(text, sp, colorRes);
        root.addView(view);
        return view;
    }

    public void section(int titleRes) {
        TextView view = text(context.getString(titleRes), 15, R.color.setup_section);
        view.setPadding(0, dp(26), 0, dp(4));
        root.addView(view);
    }

    public TextView note(CharSequence text) {
        TextView view = text(text, 14, R.color.setup_text_muted);
        view.setPadding(0, dp(8), 0, dp(4));
        root.addView(view);
        return view;
    }

    public Button button(int labelRes, View.OnClickListener onClick) {
        Button button = new Button(context);
        button.setText(labelRes);
        button.setOnClickListener(onClick);
        root.addView(button);
        return button;
    }

    public EditText input(int labelRes, int hintRes, String value, boolean numeric) {
        label(labelRes);
        EditText input = new EditText(context);
        input.setSingleLine(true);
        input.setHint(hintRes);
        input.setText(value);
        input.setTextColor(context.getColor(R.color.setup_text));
        input.setHintTextColor(context.getColor(R.color.setup_text_muted));
        input.setInputType(numeric ? InputType.TYPE_CLASS_NUMBER
                : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
        input.setImeOptions(EditorInfo.IME_ACTION_DONE);
        root.addView(input);
        return input;
    }

    public <T> Spinner choice(int labelRes, List<T> options, int selected, OnChoice onChoice) {
        label(labelRes);
        Spinner spinner = new Spinner(context);
        setOptions(spinner, options, selected);
        spinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                onChoice.chosen(position);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // Keep the current setting.
            }
        });
        root.addView(spinner);
        return spinner;
    }

    public <T> void setOptions(Spinner spinner, List<T> options, int selected) {
        ArrayAdapter<T> adapter = new ArrayAdapter<>(context, android.R.layout.simple_spinner_item, options);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        if (selected >= 0 && selected < options.size()) {
            spinner.setSelection(selected);
        }
    }

    private void label(int labelRes) {
        TextView view = text(context.getString(labelRes), 16, R.color.setup_text);
        view.setPadding(0, dp(12), 0, 0);
        root.addView(view);
    }

    private TextView text(CharSequence value, float sp, int colorRes) {
        TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(sp);
        view.setTextColor(context.getColor(colorRes));
        return view;
    }

    private int dp(int value) {
        return (int) (value * context.getResources().getDisplayMetrics().density + 0.5f);
    }
}
