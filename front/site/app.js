// Quel microservice repond ? Les memes routes que dans gateway.properties
const SERVICES = [
  ["/api/proprietaires", "ms-proprietaire"], ["/api/auth", "ms-proprietaire"], ["/api/comptes", "ms-proprietaire"],
  ["/api/veterinaires", "ms-veterinaire"], ["/api/animaux", "ms-animal"],
  ["/api/rendezvous", "ms-rendezvous"], ["/api/rappels", "ms-rendezvous"],
];

// La date en format AAAA-MM-JJ, dans "jours" jours
function jour(jours) {
  const d = new Date();
  d.setDate(d.getDate() + jours);
  return d.toLocaleDateString("en-CA");
}

// Le prochain jour ou la clinique travaille (pas samedi, pas dimanche)
function prochainJourOuvre() {
  let n = 1;
  while ([0, 6].includes(new Date(jour(n) + "T12:00").getDay())) n++;
  return jour(n);
}

// Lit le contenu du jeton JWT. La signature est verifiee par la Gateway, pas ici.
function lireJeton(jeton) {
  const milieu = jeton.split(".")[1].replace(/-/g, "+").replace(/_/g, "/");
  return JSON.parse(atob(milieu));
}

Vue.createApp({
  data() {
    return {
      session: JSON.parse(sessionStorage.getItem("session") || "null"),
      page: "",
      inscription: false, // false = connexion, true = inscription
      message: null, // { type: "ok" | "erreur", texte }
      occupe: false,
      appels: [],

      connexion: { email: "", mot_de_passe: "" },
      nouveauClient: { nom: "", prenom: "", email: "", telephone: "", mot_de_passe: "" },

      // Proprietaire
      fiche: null,
      animaux: [],
      nouvelAnimal: { nom: "", espece: "CHIEN", race: "", sexe: "M", dateNaissance: "" },
      carnet: null,
      rappels: [],

      // Docteurs (Oumaima)
      specialite: "CANINE",
      docteurs: [],
      docteur: null,
      dateChoisie: prochainJourOuvre(),
      dispo: null,

      // Reservation (Oggar)
      resa: { animalId: "", motif: "" },
      rdv: null,

      // Clinique
      veterinaires: [],
      planning: { veterinaireId: "", date: prochainJourOuvre() },
      lignes: null,
      noms: {}, // numero d'animal -> son nom
      vaccin: null,
      compte: { veterinaireId: "", email: "", mot_de_passe: "" },

      // Absences (Oumaima)
      absence: { veterinaireId: "", debut: "", fin: "", motif: "" },
      absences: [],

      especes: ["CHIEN", "CHAT", "LAPIN", "FURET", "RONGEUR", "OISEAU", "REPTILE", "AUTRE"],
      aujourdhui: jour(0),
      demain: jour(1),
    };
  },

  computed: {
    // Les onglets changent avec le role
    onglets() {
      if (!this.session) return [];
      if (this.session.role === "PROPRIETAIRE") {
        return [["animaux", "Mes animaux"], ["docteurs", "Docteurs"], ["rappels", "Rappels de vaccin"], ["fiche", "Ma fiche"]];
      }
      const liste = [["planning", "Planning"], ["absences", "Absences"]];
      if (this.session.role === "ADMIN") liste.push(["compte", "Compte vétérinaire"]);
      return liste;
    },
    estVeterinaire() {
      return this.session?.role === "VETERINAIRE";
    },
  },

  mounted() {
    if (this.session) this.ouvrir(this.onglets[0][0]);
  },

  methods: {
    // ---------- Parler a la Gateway ----------
    async api(methode, chemin, corps) {
      const debut = performance.now();
      const options = { method: methode, headers: {} };
      if (this.session) options.headers.Authorization = "Bearer " + this.session.token;
      if (corps) {
        options.headers["Content-Type"] = "application/json";
        options.body = JSON.stringify(corps);
      }
      let code = 0;
      let donnees = null;
      try {
        const reponse = await fetch(chemin, options);
        code = reponse.status;
        donnees = await reponse.json().catch(() => null);
      } catch {
        donnees = { message: "Le serveur ne répond pas." };
      }
      this.noterAppel(methode, chemin, code, Math.round(performance.now() - debut));
      if (code >= 200 && code < 300) return donnees;

      if (code === 401 && this.session) {
        this.quitter();
        throw { code, message: "Votre session est terminée. Reconnectez-vous." };
      }
      // "details" contient les erreurs de chaque champ du formulaire
      const details = Object.values(donnees?.details || {}).flat().join(" ");
      throw { code, message: [donnees?.message || "Erreur " + code, details].filter(Boolean).join(" : ") };
    },

    noterAppel(methode, chemin, code, duree) {
      const service = SERVICES.find(([debut]) => chemin.startsWith(debut))?.[1] || "gateway";
      this.appels.unshift({ cle: Date.now() + Math.random(), methode, chemin, code, duree, service });
      this.appels.splice(12);
    },

    // Lance une action, bloque les boutons pendant ce temps, et affiche l'erreur s'il y en a une
    async faire(action) {
      this.message = null;
      this.occupe = true;
      try {
        await action();
      } catch (e) {
        if (!e.code && !e.message) throw e;
        this.message = { type: "erreur", texte: e.code ? e.message + " (code " + e.code + ")" : e.message };
      } finally {
        this.occupe = false;
      }
    },
    succes(texte) {
      this.message = { type: "ok", texte };
    },

    // ---------- Compte ----------
    seConnecter() {
      return this.faire(() => this.connecter(this.connexion.email, this.connexion.mot_de_passe));
    },
    async connecter(email, motDePasse) {
      const r = await this.api("POST", "/api/auth/login", { email, mot_de_passe: motDePasse });
      this.session = { token: r.token, role: r.role, id: r.id, email, veterinaireId: lireJeton(r.token).veterinaireId || null };
      sessionStorage.setItem("session", JSON.stringify(this.session));
      this.connexion = { email: "", mot_de_passe: "" };
      this.ouvrir(this.onglets[0][0]);
    },
    sInscrire() {
      return this.faire(async () => {
        const c = this.nouveauClient;
        await this.api("POST", "/api/proprietaires", c);
        await this.connecter(c.email, c.mot_de_passe);
        this.nouveauClient = { nom: "", prenom: "", email: "", telephone: "", mot_de_passe: "" };
        this.inscription = false;
      });
    },
    quitter() {
      sessionStorage.clear();
      // On revient a zero, mais on garde la liste des appels
      Object.assign(this.$data, this.$options.data(), { appels: this.appels });
    },

    // ---------- Navigation ----------
    ouvrir(page) {
      this.page = page;
      this.carnet = null;
      this.vaccin = null;
      const chargements = {
        animaux: this.chargerAnimaux,
        rappels: async () => {
          await this.chargerAnimaux();
          await this.chargerRappels();
        },
        docteurs: async () => {
          await this.chargerDocteurs();
          await this.chargerAnimaux();
        },
        fiche: this.chargerFiche,
        planning: async () => {
          await this.chargerVeterinaires();
          await this.chargerPlanning();
        },
        absences: async () => {
          await this.chargerVeterinaires();
          await this.chargerAbsences();
        },
        compte: this.chargerVeterinaires,
      };
      return this.faire(chargements[page]);
    },

    // ---------- Proprietaire : animaux ----------
    async chargerAnimaux() {
      this.animaux = await this.api("GET", "/api/animaux?proprietaireId=" + this.session.id);
      this.animaux.forEach((a) => (this.noms[a.id] = a.nom));
    },
    ajouterAnimal() {
      return this.faire(async () => {
        const a = { ...this.nouvelAnimal, dateNaissance: this.nouvelAnimal.dateNaissance || null };
        const cree = await this.api("POST", "/api/animaux", a);
        this.nouvelAnimal = { nom: "", espece: "CHIEN", race: "", sexe: "M", dateNaissance: "" };
        await this.chargerAnimaux();
        this.succes(cree.nom + " est ajouté.");
      });
    },
    ouvrirCarnet(animal) {
      return this.faire(async () => {
        this.carnet = await this.api("GET", "/api/animaux/" + animal.id + "/historique");
      });
    },

    // ---------- Docteurs et rendez-vous ----------
    async chargerVeterinaires() {
      try {
        this.veterinaires = await this.api("GET", "/api/veterinaires");
      } catch (e) {
        // ms-veterinaire est en panne : on garde la liste deja connue, s'il y en a une
        if (e.code !== 503 || !this.veterinaires.length) throw e;
      }
      this.planning.veterinaireId ||= this.session.veterinaireId || this.veterinaires[0]?.id || "";
    },
    annuler(rdv) {
      return this.faire(async () => {
        const r = await this.api("PUT", "/api/rendezvous/" + rdv.id + "/annulation");
        Object.assign(rdv, r);
        this.succes("Rendez-vous annulé.");
      });
    },

    // ---------- Docteurs et creneaux libres (Oumaima) ----------
    async chargerDocteurs() {
      this.docteur = null;
      this.dispo = null;
      this.docteurs = await this.api("GET", "/api/veterinaires?specialite=" + this.specialite);
    },
    async chargerCreneaux() {
      this.dispo = null;
      if (!this.dateChoisie) return;
      this.dispo = await this.api("GET", "/api/veterinaires/" + this.docteur.id + "/disponibilites?date=" + this.dateChoisie);
    },

    // ---------- Absences d'un docteur (Oumaima) ----------
    async chargerAbsences() {
      this.absences = [];
      this.absence.veterinaireId ||= this.session.veterinaireId || this.veterinaires[0]?.id || "";
      if (!this.absence.veterinaireId) return;
      this.absences = await this.api("GET", "/api/veterinaires/" + this.absence.veterinaireId + "/absences");
    },
    ajouterAbsence() {
      return this.faire(async () => {
        const { veterinaireId, debut, fin, motif } = this.absence;
        await this.api("POST", "/api/veterinaires/" + veterinaireId + "/absences", { debut, fin, motif });
        this.absence = { veterinaireId, debut: "", fin: "", motif: "" };
        await this.chargerAbsences();
        this.succes("Absence ajoutée.");
      });
    },
    supprimerAbsence(a) {
      return this.faire(async () => {
        await this.api("DELETE", "/api/veterinaires/" + this.absence.veterinaireId + "/absences/" + a.id);
        await this.chargerAbsences();
        this.succes("Absence supprimée.");
      });
    },

    // ---------- Reservation (Oggar) ----------
    reserver(creneau) {
      return this.faire(async () => {
        if (!this.resa.animalId || !this.resa.motif) throw { message: "Choisissez un animal et un motif." };
        this.rdv = await this.api("POST", "/api/rendezvous", {
          animalId: this.resa.animalId, proprietaireId: this.session.id,
          veterinaireId: this.docteur.id, dateHeure: creneau.debut, motif: this.resa.motif,
        });
        this.succes("Rendez-vous réservé.");
      });
    },

    // ---------- Proprietaire : rappels (arrives par Kafka) ----------
    async chargerRappels() {
      this.rappels = await this.api("GET", "/api/rappels?proprietaireId=" + this.session.id);
    },

    // ---------- Proprietaire : sa fiche ----------
    async chargerFiche() {
      this.fiche = await this.api("GET", "/api/proprietaires/" + this.session.id);
    },
    modifierFiche() {
      return this.faire(async () => {
        const { nom, prenom, telephone, adresse, preference_notification } = this.fiche;
        // L'email ne change pas : ms-proprietaire ne le permet pas
        this.fiche = await this.api("PUT", "/api/proprietaires/" + this.session.id, { nom, prenom, telephone, adresse, preference_notification });
        this.succes("Votre fiche est à jour.");
      });
    },

    // ---------- Clinique ----------
    async chargerPlanning() {
      this.lignes = null;
      this.vaccin = null;
      if (!this.planning.veterinaireId || !this.planning.date) return;
      const p = this.planning;
      const lignes = await this.api("GET", "/api/rendezvous?veterinaireId=" + p.veterinaireId + "&date=" + p.date);
      // Le planning donne le numero de l'animal : on demande son nom a ms-animal
      for (const id of new Set(lignes.map((l) => l.animalId))) {
        if (!this.noms[id]) {
          this.noms[id] = await this.api("GET", "/api/animaux/" + id).then((a) => a.nom).catch(() => "Animal n° " + id);
        }
      }
      this.lignes = lignes;
    },
    ouvrirVaccin(ligne) {
      this.message = null;
      this.vaccin = { ligneId: ligne.id, animalId: ligne.animalId, nom: "", prochaineEcheance: "" };
    },
    vacciner() {
      return this.faire(async () => {
        const v = this.vaccin;
        const r = await this.api("POST", "/api/animaux/" + v.animalId + "/vaccinations", {
          vaccin: v.nom, date: this.aujourdhui, prochaineEcheance: v.prochaineEcheance || null,
        });
        this.vaccin = null;
        this.succes("Vaccin " + r.vaccin + " enregistré pour " + this.noms[v.animalId] + ". "
          + (r.prochaineEcheance ? "Le rappel part vers le propriétaire par Kafka." : "Pas de prochaine date, donc pas de rappel."));
      });
    },
    creerCompte() {
      return this.faire(async () => {
        const v = this.veterinaires.find((x) => x.id === this.compte.veterinaireId);
        await this.api("POST", "/api/comptes", {
          email: this.compte.email, nom: v.nom, prenom: v.prenom, role: "VETERINAIRE",
          veterinaire_id: v.id, mot_de_passe: this.compte.mot_de_passe,
        });
        this.succes("Compte créé pour Dr " + v.prenom + " " + v.nom + ". Ce compte peut maintenant se connecter.");
        this.compte = { veterinaireId: "", email: "", mot_de_passe: "" };
      });
    },

    // ---------- Affichage ----------
    heure(dateHeure) {
      return dateHeure.slice(11, 16);
    },
    dateLisible(date) {
      if (!date) return "—";
      const avecHeure = date.length > 10;
      const texte = new Date(avecHeure ? date : date + "T12:00")
        .toLocaleDateString("fr-FR", { weekday: "long", day: "numeric", month: "long", year: "numeric" });
      return avecHeure ? texte + " à " + this.heure(date) : texte;
    },
    statut(s) {
      return { PLANIFIE: "Planifié", CONFIRME: "Confirmé", ANNULE: "Annulé", TERMINE: "Terminé",
        EN_ATTENTE_VALIDATION: "À vérifier", PROGRAMME: "Programmé", ENVOYE: "Envoyé" }[s] || s;
    },
    nomRole(role) {
      return { PROPRIETAIRE: "Propriétaire", VETERINAIRE: "Vétérinaire", SECRETAIRE: "Secrétaire", ADMIN: "Admin" }[role] || role;
    },
    enMots(mot) {
      return mot ? mot.charAt(0) + mot.slice(1).toLowerCase() : "";
    },
  },
}).mount("#app");
