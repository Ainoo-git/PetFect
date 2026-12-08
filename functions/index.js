const functions = require("firebase-functions");
const admin = require("firebase-admin");

admin.initializeApp();

exports.onMascotaCreated = functions.firestore
    .document("mascotas/{mascotaId}")
    .onCreate(async (snap, context) => {
      const mascota = snap.data();
      const mascotaId = context.params.mascotaId;

      const nombre = mascota.nombre || "Una mascota";
      const estado = mascota.estado || "";
      const tipo = mascota.tipo || "mascota";

      let titulo = "Nueva publicación en PetFect";
      let cuerpo = `${nombre} ha sido publicada en PetFect`;

      if (estado === "perdido") {
        titulo = "Mascota perdida";
        cuerpo = `${nombre} se ha perdido. ¿Puedes ayudar?`;
      } else if (estado === "adopcion") {
        titulo = "Mascota en adopción";
        cuerpo = `${nombre} busca un nuevo hogar`;
      }

      // Icono por estado (debe existir en res/drawable de la app)
      let icono = "campana_noti";
      if (estado === "perdido") {
        icono = "puntero_perdido";
      } else if (estado === "adopcion") {
        icono = "puntero_adopcion";
      }

      const message = {
        notification: {
          title: titulo,
          body: cuerpo,
        },
        android: {
          notification: {
            icon: icono,
          },
        },
        data: {
          mascotaId: mascotaId,
          nombre: nombre,
          estado: estado,
          tipo: tipo,
        },
        topic: "allUsers",
      };

      try {
        await admin.messaging().send(message);
        console.log("Notificación enviada:", nombre);
      } catch (error) {
        console.error("Error enviando notificación:", error);
      }
    });
