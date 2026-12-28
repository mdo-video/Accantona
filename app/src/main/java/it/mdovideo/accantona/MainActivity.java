package it.mdovideo.accantona;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONObject;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import java.util.UUID;

public class MainActivity extends Activity {
    private static final String PREF = "accantona_local", RECORDS = "records_v1";
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ITALY);
    private SharedPreferences prefs;
    private List<Invoice> invoices = new ArrayList<>();
    private boolean dark, history;
    private int bg, card, elevated, ink, muted, accent, onAccent, greenPanel, greenInk, line, warmPanel, warmInk;
    private LinearLayout root, body, navigation;
    private ScrollView scroll;
    private String draft = "";
    private int year = LocalDate.now().getYear();
    private Status status = Status.ALL;
    private boolean storageError;
    enum Status { ALL, PENDING, DONE }

    static class Invoice {
        final String id, note;
        final LocalDate date;
        final long cents;
        final boolean done;
        Invoice(String id, long cents, LocalDate date, String note, boolean done) {
            this.id=id; this.cents=cents; this.date=date; this.note=note; this.done=done;
        }
        JSONObject json() throws Exception {
            return new JSONObject().put("id",id).put("cents",cents).put("date",date.toString()).put("note",note).put("done",done);
        }
        static Invoice read(JSONObject j) throws Exception {
            long cents=j.getLong("cents");
            if (cents<=0 || cents>Money.MAX_CENTS) throw new IllegalArgumentException("Invalid cents");
            return new Invoice(j.getString("id"),cents,LocalDate.parse(j.getString("date")),j.optString("note",""),j.optBoolean("done"));
        }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (state!=null) {
            history=state.getBoolean("history"); draft=state.getString("draft","");
            year=state.getInt("year",year);
            try { status=Status.valueOf(state.getString("filter","ALL")); } catch(Exception ignored) {}
        }
        prefs=getSharedPreferences(PREF,MODE_PRIVATE);
        load();
        dark=(getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
        palette();
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        if (Build.VERSION.SDK_INT>=29) { getWindow().setStatusBarContrastEnforced(false); getWindow().setNavigationBarContrastEnforced(false); }
        if (Build.VERSION.SDK_INT>=30) {
            getWindow().setDecorFitsSystemWindows(false);
        } else {
            getWindow().getDecorView().setSystemUiVisibility(1280|512|(dark?0:8192|16));
        }
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        root=vertical(); root.setBackgroundColor(bg); root.setFocusableInTouchMode(true);
        root.setOnApplyWindowInsetsListener((v,insets)->{
            int top,bottom,left,right;
            if (Build.VERSION.SDK_INT>=30) {
                android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
                android.graphics.Insets ime=insets.getInsets(WindowInsets.Type.ime());
                top=bars.top; bottom=Math.max(bars.bottom,ime.bottom); left=bars.left; right=bars.right;
            } else {
                top=insets.getSystemWindowInsetTop(); bottom=insets.getSystemWindowInsetBottom();
                left=insets.getSystemWindowInsetLeft(); right=insets.getSystemWindowInsetRight();
            }
            root.setPadding(left,top,right,bottom);
            return insets;
        });
        setContentView(root);
        show();
        root.requestApplyInsets();
        // The controller can be null until the decor view has been attached, especially
        // during a cold launch on OEM Android builds. Configure it only when available.
        root.post(this::applySystemBarsAppearance);
    }

    private void applySystemBarsAppearance() {
        if (Build.VERSION.SDK_INT >= 30 && root != null && root.isAttachedToWindow()) {
            android.view.WindowInsetsController controller = root.getWindowInsetsController();
            if (controller != null) {
                int mask = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
                        | android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
                controller.setSystemBarsAppearance(dark ? 0 : mask, mask);
            }
        }
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) applySystemBarsAppearance();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putBoolean("history",history); out.putString("draft",draft); out.putInt("year",year); out.putString("filter",status.name());
    }

    private void palette() {
        bg=c(dark?"#0F1712":"#F3F7F3"); card=c(dark?"#19251E":"#FFFFFF");
        elevated=c(dark?"#24352B":"#E7EFE9"); ink=c(dark?"#E8F0E9":"#17291E");
        muted=c(dark?"#ADBCB0":"#596E60"); accent=c(dark?"#8EE0AC":"#236B46");
        onAccent=c(dark?"#103522":"#FFFFFF"); greenPanel=c(dark?"#224934":"#D7F2DF");
        greenInk=c(dark?"#BDFFD2":"#185333"); line=c(dark?"#35483B":"#D3DFD5");
        warmPanel=c(dark?"#463A21":"#F6EACD"); warmInk=c(dark?"#F4D687":"#755216");
    }
    private int c(String hex) { return Color.parseColor(hex); }
    private int dp(float x) { return (int)(getResources().getDisplayMetrics().density*x+0.5f); }
    private int width() { return dp(Math.max(100, Math.min(620, getResources().getConfiguration().screenWidthDp-32))); }
    private GradientDrawable shape(int color,float radius) {
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }
    private GradientDrawable bordered(int color,float radius,int border) {
        GradientDrawable d=shape(color,radius); d.setStroke(dp(1),border); return d;
    }
    private void touch(View v,int color,float radius) {
        v.setBackground(new RippleDrawable(ColorStateList.valueOf(dark?0x22FFFFFF:0x16000000),shape(color,radius),shape(Color.WHITE,radius)));
    }
    private LinearLayout vertical() { LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); return l; }
    private LinearLayout row() { LinearLayout l=new LinearLayout(this); l.setOrientation(LinearLayout.HORIZONTAL); l.setGravity(Gravity.CENTER_VERTICAL); return l; }
    private TextView text(String value,int sp,int color,boolean bold) {
        TextView t=new TextView(this); t.setText(value); t.setTextSize(sp); t.setTextColor(color);
        t.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",Typeface.NORMAL));
        t.setIncludeFontPadding(true); return t;
    }
    private TextView money(long value,int sp,int color) {
        TextView t=text(Money.euro(value),sp,color,true);
        t.setSingleLine(true); t.setAutoSizeTextTypeUniformWithConfiguration(14,sp,1,android.util.TypedValue.COMPLEX_UNIT_SP);
        return t;
    }
    private void space(LinearLayout l,int height) { l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(height))); }
    private void gap(LinearLayout l,int width) { l.addView(new View(this),new LinearLayout.LayoutParams(dp(width),1)); }
    private void expand(LinearLayout l,View child) { l.addView(child,new LinearLayout.LayoutParams(0,-2,1)); }
    private LinearLayout panel(int color) {
        LinearLayout l=vertical(); l.setBackground(shape(color,26)); l.setPadding(dp(18),dp(16),dp(18),dp(16)); return l;
    }
    private TextView button(String title,int color,int label,Runnable action) {
        TextView v=text(title,15,label,true); v.setGravity(Gravity.CENTER); v.setMinHeight(dp(48)); v.setPadding(dp(14),dp(10),dp(14),dp(10));
        touch(v,color,24); v.setClickable(true); v.setFocusable(true); v.setOnClickListener(x->action.run()); return v;
    }
    private void full(LinearLayout parent,View v) { parent.addView(v,new LinearLayout.LayoutParams(-1,-2)); }
    private void setEnabled(TextView button,boolean enabled) { button.setEnabled(enabled); button.setAlpha(enabled?1f:0.45f); }
    private void show() {
        root.removeAllViews();
        LinearLayout header=vertical();
        header.setPadding(0,dp(9),0,dp(8));
        header.addView(text("Accantona",32,ink,true));
        header.addView(text(history?"I tuoi incassi e accantonamenti":"Calcola il 30% dei tuoi incassi",14,muted,false));
        addCentered(root,header);
        scroll=new ScrollView(this); scroll.setFillViewport(false); scroll.setClipToPadding(false); scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        FrameLayout center=new FrameLayout(this);
        scroll.addView(center,new ScrollView.LayoutParams(-1,-2));
        body=vertical(); body.setPadding(0,dp(5),0,dp(16));
        FrameLayout.LayoutParams content=new FrameLayout.LayoutParams(width(),-2,Gravity.TOP|Gravity.CENTER_HORIZONTAL);
        center.addView(body,content);
        if (storageError) { LinearLayout error=panel(warmPanel); error.addView(text("Lo storico non è leggibile. Nessun dato sarà sovrascritto.",14,warmInk,true)); full(body,error); space(body,12); }
        if(history) showHistory(); else showCalculator();
        navigation=row(); navigation.setPadding(dp(5),dp(5),dp(5),dp(5)); navigation.setBackground(shape(elevated,28));
        expand(navigation,button("Calcola",history?elevated:accent,history?muted:onAccent,()->switchPage(false)));
        gap(navigation,6);
        expand(navigation,button("Storico",history?accent:elevated,history?onAccent:muted,()->switchPage(true)));
        LinearLayout.LayoutParams navParams=new LinearLayout.LayoutParams(width(),-2); navParams.gravity=Gravity.CENTER_HORIZONTAL; navParams.bottomMargin=dp(8);
        root.addView(navigation,navParams);
        root.requestFocus();
    }
    private void addCentered(LinearLayout parent,View child) {
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(width(),-2); p.gravity=Gravity.CENTER_HORIZONTAL; parent.addView(child,p);
    }
    private void switchPage(boolean h) {
        if (history==h) return;
        hideKeyboard(); history=h; show();
    }
    private void hideKeyboard() {
        View view=getCurrentFocus();
        if(view!=null) ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(view.getWindowToken(),0);
    }
    private EditText amountField(String value) {
        EditText e=new EditText(this); e.setText(value); e.setHint("0,00"); e.setTextColor(ink); e.setHintTextColor(muted);
        e.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL)); e.setTextSize(34);
        e.setSingleLine(true); e.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
        e.setPadding(dp(12),dp(7),dp(12),dp(7)); e.setBackground(bordered(elevated,17,line));
        e.setContentDescription("Importo in euro"); return e;
    }
    private void watch(EditText field,Runnable update) {
        field.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){ update.run(); }
            public void afterTextChanged(Editable s){}
        });
    }
    private void showCalculator() {
        LinearLayout entry=panel(card);
        entry.addView(text("Importo incassato",15,muted,true)); space(entry,9);
        LinearLayout entryRow=row();
        EditText amount=amountField(draft);
        entryRow.addView(amount,new LinearLayout.LayoutParams(0,dp(68),1));
        gap(entryRow,12); entryRow.addView(text("€",27,muted,true));
        full(entry,entryRow); full(body,entry); space(body,12);
        LinearLayout reserved=panel(greenPanel);
        LinearLayout reservedHead=row(); expand(reservedHead,text("Da accantonare",15,greenInk,true));
        reservedHead.addView(text("30%",15,greenInk,true)); full(reserved,reservedHead);
        TextView reservedValue=money(0,46,greenInk); full(reserved,reservedValue);
        TextView copy=button("Copia importo",accent,onAccent,()->{
            Long v=Money.parse(amount.getText().toString()); if(v!=null&&v>0) copyAmount(Money.reserve(v));
        });
        space(reserved,8); full(reserved,copy); full(body,reserved); space(body,12);
        LinearLayout available=panel(card);
        LinearLayout availableHead=row(); expand(availableHead,text("Ti rimane",15,muted,true)); availableHead.addView(text("70%",15,muted,true)); full(available,availableHead);
        TextView availableValue=money(0,35,ink); full(available,availableValue);
        LinearLayout bar=row(); bar.setBackground(shape(elevated,8)); bar.setClipToOutline(true);
        View left=new View(this); left.setBackgroundColor(accent); View right=new View(this); right.setBackgroundColor(elevated);
        bar.addView(left,new LinearLayout.LayoutParams(0,dp(9),30)); bar.addView(right,new LinearLayout.LayoutParams(0,dp(9),70));
        space(available,10); full(available,bar); full(body,available); space(body,12);
        TextView save=button("Registra incasso",accent,onAccent,()->{
            Long value=Money.parse(amount.getText().toString()); if(value!=null&&value>0) editInvoice(null,value);
        });
        full(body,save); space(body,6);
        TextView reset=button("Azzera",bg,muted,()->{ amount.setText(""); amount.requestFocus(); }); full(body,reset);
        space(body,8); TextView info=text("Il 30% è la quota di accantonamento scelta da te, non il calcolo delle imposte dovute.",12,muted,false); full(body,info);
        Runnable update=()->{
            draft=amount.getText().toString();
            Long value=Money.parse(draft);
            boolean valid=value!=null&&value>0;
            reservedValue.setText(value==null?(draft.trim().isEmpty()?Money.euro(0):"—"):Money.euro(Money.reserve(value)));
            availableValue.setText(value==null?(draft.trim().isEmpty()?Money.euro(0):"—"):Money.euro(Money.available(value)));
            setEnabled(copy,valid); setEnabled(save,valid&&!storageError);
            if(!draft.trim().isEmpty()&&value==null) amount.setError("Inserisci un importo valido (massimo 2 decimali)");
            else amount.setError(null);
        };
        watch(amount,update); update.run();
        if(draft.isEmpty()) { reservedValue.setText(Money.euro(0)); availableValue.setText(Money.euro(0)); }
    }

    private void copyAmount(long cents) {
        ClipData clip=ClipData.newPlainText("Importo da accantonare",Money.decimal(cents));
        if(Build.VERSION.SDK_INT>=33) { android.os.PersistableBundle extras=new android.os.PersistableBundle(); extras.putBoolean(android.content.ClipDescription.EXTRA_IS_SENSITIVE,true); clip.getDescription().setExtras(extras); }
        ((ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(clip);
        Toast.makeText(this,"Copiato: "+Money.euro(cents),Toast.LENGTH_SHORT).show();
    }

    private void load() {
        try {
            JSONArray a=new JSONArray(prefs.getString(RECORDS,"[]"));
            List<Invoice> list=new ArrayList<>();
            for(int i=0;i<a.length();i++) list.add(Invoice.read(a.getJSONObject(i)));
            invoices=list;
        } catch(Exception e) { storageError=true; invoices=new ArrayList<>(); }
    }
    private boolean persist(List<Invoice> next) {
        if(storageError) { Toast.makeText(this,"Storico non disponibile",Toast.LENGTH_LONG).show(); return false; }
        try {
            JSONArray a=new JSONArray(); for(Invoice v:next) a.put(v.json());
            if(!prefs.edit().putString(RECORDS,a.toString()).commit()) throw new IllegalStateException("Write failed");
            invoices=next; return true;
        } catch(Exception e) { Toast.makeText(this,"Non è stato possibile salvare: riprova.",Toast.LENGTH_LONG).show(); return false; }
    }
    private void replace(Invoice old,Invoice updated) {
        List<Invoice> next=new ArrayList<>(invoices);
        next.removeIf(v->v.id.equals(old.id)); if(updated!=null) next.add(updated);
        if(persist(next)) show();
    }
    private int dialogTheme() { return dark?android.R.style.Theme_Material_Dialog_Alert:android.R.style.Theme_Material_Light_Dialog_Alert; }

    private void editInvoice(Invoice existing,long cents) {
        hideKeyboard();
        LinearLayout form=vertical(); form.setPadding(dp(22),dp(8),dp(22),dp(4));
        form.addView(text("Importo incassato (€)",14,muted,true)); space(form,5);
        EditText amount=amountField(Money.decimal(cents)); full(form,amount);
        space(form,12);
        EditText note=new EditText(this); note.setTextColor(ink); note.setHintTextColor(muted); note.setHint("Cliente / fattura (facoltativo)");
        note.setSingleLine(true); note.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        note.setFilters(new android.text.InputFilter[]{ new android.text.InputFilter.LengthFilter(120) });
        note.setText(existing==null?"":existing.note); full(form,note); space(form,12);
        LocalDate[] date={existing==null?LocalDate.now():existing.date};
        TextView chooseDate=button("Data incasso · "+DATE.format(date[0]),elevated,ink,()->{});
        chooseDate.setOnClickListener(v->{
            DatePickerDialog picker=new DatePickerDialog(this,dialogTheme(),(view,y,m,d)->{
                date[0]=LocalDate.of(y,m+1,d); chooseDate.setText("Data incasso · "+DATE.format(date[0]));
            },date[0].getYear(),date[0].getMonthValue()-1,date[0].getDayOfMonth());
            picker.getDatePicker().setMaxDate(System.currentTimeMillis()); picker.show();
        });
        full(form,chooseDate); space(form,8);
        TextView preview=text("",15,accent,true); full(form,preview);
        CheckBox done=new CheckBox(this); done.setText("Accantonamento già effettuato"); done.setTextColor(ink);
        done.setButtonTintList(ColorStateList.valueOf(accent)); done.setChecked(existing!=null&&existing.done); full(form,done);
        ScrollView container=new ScrollView(this); container.addView(form);
        AlertDialog dialog=new AlertDialog.Builder(this,dialogTheme()).setTitle(existing==null?"Registra incasso":"Modifica incasso").setView(container)
            .setNegativeButton("Annulla",null).setPositiveButton("Salva",null).create();
        dialog.setOnShowListener(v->{
            if(dialog.getWindow()!=null) dialog.getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN|WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
            Runnable update=()->{
                Long value=Money.parse(amount.getText().toString());
                preview.setText(value!=null?"30% · "+Money.euro(Money.reserve(value)):"Importo non valido");
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(value!=null&&value>0);
            };
            watch(amount,()->{
                Long v2=Money.parse(amount.getText().toString());
                // Changed amounts must be explicitly confirmed again.
                if(existing!=null&&v2!=null&&v2!=existing.cents) done.setChecked(false);
                update.run();
            }); update.run();
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b->{
                Long value=Money.parse(amount.getText().toString()); if(value==null||value<=0) return;
                Invoice inv=new Invoice(existing==null?UUID.randomUUID().toString():existing.id,value,date[0],note.getText().toString().trim(),done.isChecked());
                List<Invoice> list=new ArrayList<>(invoices); if(existing!=null) list.removeIf(x->x.id.equals(existing.id)); list.add(inv);
                if(persist(list)){
                    if(existing==null) draft="";
                    year=inv.date.getYear(); history=true; status=Status.ALL; dialog.dismiss(); show();
                    Toast.makeText(this,"Incasso salvato",Toast.LENGTH_SHORT).show();
                }
            });
        });
        dialog.show();
    }

    private void totalRow(LinearLayout l,String label,long value,int color) {
        LinearLayout r=row(); expand(r,text(label,14,muted,true)); r.addView(money(value,18,color)); full(l,r);
    }
    private void chooseYear() {
        TreeSet<Integer> years=new TreeSet<>(Collections.reverseOrder()); years.add(LocalDate.now().getYear()); years.add(year);
        for(Invoice i:invoices) years.add(i.date.getYear());
        String[] items=years.stream().map(String::valueOf).toArray(String[]::new);
        int selected=new ArrayList<>(years).indexOf(year);
        new AlertDialog.Builder(this,dialogTheme()).setTitle("Anno degli incassi").setSingleChoiceItems(items,selected,(d,which)->{
            year=Integer.parseInt(items[which]); d.dismiss(); show();
        }).setNegativeButton("Annulla",null).show();
    }
    private void showHistory() {
        List<Invoice> yearly=new ArrayList<>();
        long income=0,total=0,done=0,available=0;
        for(Invoice i:invoices) if(i.date.getYear()==year) {
            yearly.add(i); income+=i.cents; long r=Money.reserve(i.cents); total+=r; available+=Money.available(i.cents); if(i.done) done+=r;
        }
        yearly.sort(Comparator.comparing((Invoice i)->i.date).reversed().thenComparing(i->i.id));
        LinearLayout yearRow=row(); expand(yearRow,text("Riepilogo annuale",19,ink,true));
        yearRow.addView(button(year+"  ▾",elevated,ink,this::chooseYear)); full(body,yearRow); space(body,10);
        LinearLayout summary=panel(card);
        summary.addView(text("Accantonamento previsto",14,muted,true)); full(summary,money(total,36,ink)); space(summary,10);
        totalRow(summary,"Accantonato",done,accent); space(summary,7); totalRow(summary,"Ancora da accantonare",total-done,warmInk); space(summary,12);
        View divider=new View(this); divider.setBackgroundColor(line); summary.addView(divider,new LinearLayout.LayoutParams(-1,dp(1))); space(summary,12);
        totalRow(summary,"Incassato",income,ink); space(summary,7); totalRow(summary,"Disponibile (70%)",available,ink);
        full(body,summary); space(body,18);
        LinearLayout title=row(); expand(title,text("Incassi registrati",20,ink,true)); title.addView(text(String.valueOf(yearly.size()),14,muted,false)); full(body,title); space(body,9);
        LinearLayout filter=row(); filter.setBackground(shape(elevated,25)); filter.setPadding(dp(4),dp(4),dp(4),dp(4));
        for(Status s:Status.values()){
            String label=s==Status.ALL?"Tutti":s==Status.PENDING?"Da fare":"Fatti";
            expand(filter,button(label,status==s?accent:elevated,status==s?onAccent:muted,()->{ status=s; show(); }));
        }
        full(body,filter); space(body,10);
        int shown=0; for(Invoice inv:yearly){
            if(status==Status.PENDING&&inv.done || status==Status.DONE&&!inv.done) continue;
            invoiceCard(inv); shown++;
        }
        if(shown==0) {
            LinearLayout empty=panel(card); empty.setGravity(Gravity.CENTER);
            empty.addView(text(yearly.isEmpty()?"Nessun incasso registrato":"Nessun incasso in questo filtro",16,ink,true));
            if(yearly.isEmpty()) { space(empty,9); full(empty,button("Registra il primo incasso",accent,onAccent,()->switchPage(false))); }
            full(body,empty);
        }
    }
    private void invoiceCard(Invoice inv) {
        LinearLayout p=panel(card);
        LinearLayout top=row();
        LinearLayout detail=vertical();
        detail.addView(text(inv.note.trim().isEmpty()?"Incasso":inv.note,17,ink,true));
        detail.addView(text(DATE.format(inv.date),13,muted,false)); expand(top,detail);
        TextView amt=money(inv.cents,22,ink); amt.setMaxWidth(dp(160)); top.addView(amt); full(p,top); space(p,10);
        LinearLayout lower=row(); expand(lower,text("Da accantonare · 30%",13,muted,true)); lower.addView(money(Money.reserve(inv.cents),23,accent)); full(p,lower); space(p,9);
        TextView toggle=button(inv.done?"✓ Accantonato · annulla":"Segna come accantonato",inv.done?greenPanel:warmPanel,inv.done?greenInk:warmInk,()->replace(inv,new Invoice(inv.id,inv.cents,inv.date,inv.note,!inv.done)));
        full(p,toggle); space(p,6);
        LinearLayout actions=row();
        expand(actions,button("Copia",elevated,ink,()->copyAmount(Money.reserve(inv.cents))));
        gap(actions,6); expand(actions,button("Modifica",elevated,ink,()->editInvoice(inv,inv.cents)));
        gap(actions,6); expand(actions,button("Elimina",elevated,ink,()->new AlertDialog.Builder(this,dialogTheme()).setTitle("Eliminare questo incasso?").setMessage("L’incasso e il relativo accantonamento saranno rimossi dallo storico.").setNegativeButton("Annulla",null).setPositiveButton("Elimina",(d,w)->replace(inv,null)).show()));
        full(p,actions); full(body,p); space(body,10);
    }

    @Override public void onBackPressed() {
        if (history) switchPage(false); else super.onBackPressed();
    }
}
