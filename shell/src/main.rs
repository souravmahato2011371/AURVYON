use chrono::Local;
use gtk::prelude::*;
use gtk::{Application, ApplicationWindow, Box as GtkBox, Button, CenterBox, Label, Orientation};
use gtk4_layer_shell::{Edge, Layer, LayerShell};
use std::process::Command;

const APP_ID: &str = "org.aurvyon.Shell";

fn load_theme() {
    let provider = gtk::CssProvider::new();
    provider.load_from_data(include_str!("../theme/aurvyon.css"));
    if let Some(display) = gtk::gdk::Display::default() {
        gtk::style_context_add_provider_for_display(
            &display,
            &provider,
            gtk::STYLE_PROVIDER_PRIORITY_APPLICATION,
        );
    }
}

fn build_panel(app: &Application) {
    load_theme();

    let window = ApplicationWindow::new(app);
    window.set_title(Some("AURVYON Panel"));
    window.set_default_size(1200, 58);
    window.set_resizable(false);
    window.init_layer_shell();
    window.set_layer(Layer::Top);
    window.set_anchor(Edge::Top, true);
    window.set_anchor(Edge::Left, true);
    window.set_anchor(Edge::Right, true);
    window.set_margin(Edge::Top, 8);
    window.set_margin(Edge::Left, 12);
    window.set_margin(Edge::Right, 12);
    window.auto_exclusive_zone_enable();

    let panel = CenterBox::new();
    panel.add_css_class("aurvyon-panel");
    panel.set_height_request(58);

    let brand = Label::new(Some("AURVYON"));
    brand.add_css_class("aurvyon-brand");
    brand.set_margin_start(14);
    brand.set_margin_end(14);
    panel.set_start_widget(Some(&brand));

    let clock_stack = GtkBox::new(Orientation::Vertical, 0);
    clock_stack.set_halign(gtk::Align::Center);
    let time = Label::new(None);
    time.add_css_class("aurvyon-time");
    let date = Label::new(None);
    date.add_css_class("aurvyon-date");
    clock_stack.append(&time);
    clock_stack.append(&date);
    panel.set_center_widget(Some(&clock_stack));

    let install_button = Button::with_label("INSTALL AURVYON");
    install_button.add_css_class("aurvyon-panel-button");
    install_button.set_tooltip_text(Some(
        "Open the guided installer. Disk changes require your explicit confirmation.",
    ));
    install_button.set_margin_start(10);
    install_button.set_margin_end(10);
    install_button.connect_clicked(|_| {
        if let Err(error) = Command::new("aurvyon-installer").spawn() {
            eprintln!("Unable to open the AURVYON installer: {error}");
        }
    });
    panel.set_end_widget(Some(&install_button));

    let update_clock = {
        let time = time.clone();
        let date = date.clone();
        move || {
            let now = Local::now();
            time.set_text(&now.format("%H:%M").to_string());
            date.set_text(&now.format("%A  ·  %d %B").to_string());
        }
    };
    update_clock();
    gtk::glib::timeout_add_seconds_local(15, move || {
        update_clock();
        gtk::glib::ControlFlow::Continue
    });

    window.set_child(Some(&panel));
    window.present();
}

fn main() {
    let app = Application::builder().application_id(APP_ID).build();
    app.connect_activate(build_panel);
    app.run();
}
