package com.example.recipevault;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;

public class MainActivity extends Activity {
    private static final int PICK_IMAGE_REQUEST = 1001;
    private static final String PREFS_NAME = "recipe_vault_storage";
    private static final String KEY_RECIPES = "recipes_json";

    private final ArrayList<Recipe> recipes = new ArrayList<>();
    private Uri selectedImageUri;
    private ImageView selectedImagePreview;
    private Screen currentScreen = Screen.LIST;

    private enum Screen {
        LIST,
        ADD,
        DETAILS
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        loadRecipes();
        showRecipeList();
    }

    private void showRecipeList() {
        currentScreen = Screen.LIST;
        selectedImageUri = null;
        selectedImagePreview = null;

        LinearLayout root = baseLayout();

        TextView title = titleText("Recipe Vault");
        root.addView(title);

        TextView subtitle = normalText("Twoja prosta książka z przepisami kulinarnymi.");
        subtitle.setGravity(Gravity.CENTER);
        root.addView(subtitle);

        Button addButton = new Button(this);
        addButton.setText("Dodaj nowy przepis");
        root.addView(addButton);

        if (recipes.isEmpty()) {
            TextView emptyText = normalText("Nie masz jeszcze żadnych przepisów. Kliknij przycisk wyżej i dodaj pierwszy przepis.");
            emptyText.setPadding(0, dp(22), 0, 0);
            root.addView(emptyText);
        } else {
            ListView listView = new ListView(this);
            ArrayList<String> listItems = new ArrayList<>();

            for (Recipe recipe : recipes) {
                listItems.add(recipe.title + "\n" + makeShort(recipe.ingredients));
            }

            ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, listItems);
            listView.setAdapter(adapter);
            root.addView(listView, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    0,
                    1
            ));

            listView.setOnItemClickListener(new AdapterView.OnItemClickListener() {
                @Override
                public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                    showRecipeDetails(position);
                }
            });
        }

        addButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddRecipeForm();
            }
        });

        setContentView(root);
    }

    private void showAddRecipeForm() {
        currentScreen = Screen.ADD;
        selectedImageUri = null;

        ScrollView scrollView = new ScrollView(this);
        LinearLayout root = baseLayout();
        scrollView.addView(root);

        root.addView(titleText("Nowy przepis"));

        selectedImagePreview = new ImageView(this);
        selectedImagePreview.setAdjustViewBounds(true);
        selectedImagePreview.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        selectedImagePreview.setImageResource(android.R.drawable.ic_menu_gallery);
        root.addView(selectedImagePreview, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(220)
        ));

        Button chooseImageButton = new Button(this);
        chooseImageButton.setText("Wybierz zdjęcie");
        root.addView(chooseImageButton);

        final EditText titleInput = new EditText(this);
        titleInput.setHint("Nazwa przepisu, np. Naleśniki");
        titleInput.setSingleLine(false);
        root.addView(titleInput);

        final EditText ingredientsInput = new EditText(this);
        ingredientsInput.setHint("Składniki, najlepiej każdy od nowej linijki");
        ingredientsInput.setMinLines(5);
        ingredientsInput.setGravity(Gravity.TOP);
        root.addView(ingredientsInput);

        final EditText descriptionInput = new EditText(this);
        descriptionInput.setHint("Opis przygotowania");
        descriptionInput.setMinLines(6);
        descriptionInput.setGravity(Gravity.TOP);
        root.addView(descriptionInput);

        Button saveButton = new Button(this);
        saveButton.setText("Zapisz przepis");
        root.addView(saveButton);

        Button backButton = new Button(this);
        backButton.setText("Wróć bez zapisywania");
        root.addView(backButton);

        chooseImageButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openImagePicker();
            }
        });

        saveButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String title = titleInput.getText().toString().trim();
                String ingredients = ingredientsInput.getText().toString().trim();
                String description = descriptionInput.getText().toString().trim();

                if (title.isEmpty()) {
                    toast("Wpisz nazwę przepisu");
                    return;
                }

                if (ingredients.isEmpty()) {
                    toast("Wpisz składniki");
                    return;
                }

                if (description.isEmpty()) {
                    toast("Wpisz opis przygotowania");
                    return;
                }

                String imageUriText = selectedImageUri == null ? "" : selectedImageUri.toString();
                recipes.add(new Recipe(title, ingredients, description, imageUriText));
                saveRecipes();
                toast("Zapisano przepis");
                showRecipeList();
            }
        });

        backButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showRecipeList();
            }
        });

        setContentView(scrollView);
    }

    private void showRecipeDetails(final int index) {
        if (index < 0 || index >= recipes.size()) {
            showRecipeList();
            return;
        }

        currentScreen = Screen.DETAILS;
        Recipe recipe = recipes.get(index);

        ScrollView scrollView = new ScrollView(this);
        LinearLayout root = baseLayout();
        scrollView.addView(root);

        root.addView(titleText(recipe.title));

        if (recipe.imageUri != null && !recipe.imageUri.isEmpty()) {
            ImageView imageView = new ImageView(this);
            imageView.setAdjustViewBounds(true);
            imageView.setScaleType(ImageView.ScaleType.CENTER_CROP);
            try {
                imageView.setImageURI(Uri.parse(recipe.imageUri));
            } catch (Exception ignored) {
                imageView.setImageResource(android.R.drawable.ic_menu_report_image);
            }
            root.addView(imageView, new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    dp(260)
            ));
        }

        root.addView(sectionHeader("Składniki"));
        root.addView(normalText(recipe.ingredients));

        root.addView(sectionHeader("Przygotowanie"));
        root.addView(normalText(recipe.description));

        Button deleteButton = new Button(this);
        deleteButton.setText("Usuń przepis");
        root.addView(deleteButton);

        Button backButton = new Button(this);
        backButton.setText("Wróć do listy");
        root.addView(backButton);

        deleteButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (index >= 0 && index < recipes.size()) {
                    recipes.remove(index);
                    saveRecipes();
                    toast("Usunięto przepis");
                }
                showRecipeList();
            }
        });

        backButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showRecipeList();
            }
        });

        setContentView(scrollView);
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        startActivityForResult(intent, PICK_IMAGE_REQUEST);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);

        if (requestCode == PICK_IMAGE_REQUEST && resultCode == RESULT_OK && data != null && data.getData() != null) {
            selectedImageUri = data.getData();

            try {
                int flags = data.getFlags() & Intent.FLAG_GRANT_READ_URI_PERMISSION;
                getContentResolver().takePersistableUriPermission(selectedImageUri, flags);
            } catch (Exception ignored) {
                // Nie każdy picker wspiera stałe uprawnienia. Aplikacja dalej działa bez wywalania błędu.
            }

            if (selectedImagePreview != null) {
                selectedImagePreview.setImageURI(selectedImageUri);
            }
        }
    }

    private void saveRecipes() {
        JSONArray array = new JSONArray();

        for (Recipe recipe : recipes) {
            JSONObject object = new JSONObject();
            try {
                object.put("title", recipe.title);
                object.put("ingredients", recipe.ingredients);
                object.put("description", recipe.description);
                object.put("imageUri", recipe.imageUri);
                array.put(object);
            } catch (JSONException e) {
                toast("Błąd zapisu przepisu");
            }
        }

        SharedPreferences preferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        preferences.edit().putString(KEY_RECIPES, array.toString()).apply();
    }

    private void loadRecipes() {
        SharedPreferences preferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String json = preferences.getString(KEY_RECIPES, "[]");
        recipes.clear();

        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject object = array.getJSONObject(i);
                recipes.add(new Recipe(
                        object.optString("title", "Bez nazwy"),
                        object.optString("ingredients", ""),
                        object.optString("description", ""),
                        object.optString("imageUri", "")
                ));
            }
        } catch (JSONException e) {
            preferences.edit().remove(KEY_RECIPES).apply();
            toast("Dane były uszkodzone, więc wyczyszczono zapisane przepisy");
        }
    }

    @Override
    public void onBackPressed() {
        if (currentScreen == Screen.ADD || currentScreen == Screen.DETAILS) {
            showRecipeList();
        } else {
            super.onBackPressed();
        }
    }

    private LinearLayout baseLayout() {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(dp(16), dp(16), dp(16), dp(16));
        return layout;
    }

    private TextView titleText(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(28);
        view.setGravity(Gravity.CENTER);
        view.setPadding(0, 0, 0, dp(12));
        return view;
    }

    private TextView sectionHeader(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(22);
        view.setPadding(0, dp(20), 0, dp(6));
        return view;
    }

    private TextView normalText(String text) {
        TextView view = new TextView(this);
        view.setText(text);
        view.setTextSize(17);
        view.setPadding(0, dp(4), 0, dp(10));
        return view;
    }

    private String makeShort(String text) {
        String cleanText = text.replace("\n", ", ");
        if (cleanText.length() > 75) {
            return cleanText.substring(0, 75) + "...";
        }
        return cleanText;
    }

    private int dp(int value) {
        float density = getResources().getDisplayMetrics().density;
        return (int) (value * density + 0.5f);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private static class Recipe {
        final String title;
        final String ingredients;
        final String description;
        final String imageUri;

        Recipe(String title, String ingredients, String description, String imageUri) {
            this.title = title;
            this.ingredients = ingredients;
            this.description = description;
            this.imageUri = imageUri;
        }
    }
}
