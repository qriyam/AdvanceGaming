const functions = require("firebase-functions");
const admin = require("firebase-admin");

admin.initializeApp();

/**
 * Firestore trigger: যখন `notifications` collection-এ নতুন document তৈরি হয়,
 * এই Cloud Function FCM topic-এ push notification পাঠাবে।
 */
exports.sendTopicNotification = functions.firestore
  .document("notifications/{notifId}")
  .onCreate(async (snap, context) => {
    const data = snap.data();

    if (!data) return null;

    const { title, body, topic = "users" } = data;

    if (!title || !body) {
      console.log("Title বা body নেই, skip করা হচ্ছে।");
      return null;
    }

    const message = {
      notification: {
        title: title,
        body: body,
      },
      android: {
        priority: "high",
        notification: {
          sound: "default",
          channelId: "game_notifications",
        },
      },
      topic: topic,
    };

    try {
      const response = await admin.messaging().send(message);
      console.log("FCM পাঠানো সফল:", response);

      // Document-এ status আপডেট করো
      await snap.ref.update({
        status: "sent",
        fcmResponse: response,
        sentAt: admin.firestore.FieldValue.serverTimestamp(),
      });

      return response;
    } catch (error) {
      console.error("FCM পাঠাতে সমস্যা:", error);
      await snap.ref.update({ status: "failed", error: error.message });
      return null;
    }
  });

/**
 * Admin custom claim সেট করার HTTP function।
 * শুধু existing admin-রা call করতে পারবে।
 * Usage: POST https://YOUR_REGION-YOUR_PROJECT.cloudfunctions.net/setAdminClaim
 * Body: { "uid": "TARGET_USER_UID" }
 */
exports.setAdminClaim = functions.https.onCall(async (data, context) => {
  // Caller-কে admin হতে হবে
  if (!context.auth || context.auth.token.admin !== true) {
    throw new functions.https.HttpsError(
      "permission-denied",
      "শুধুমাত্র Admin এই কাজ করতে পারবে।"
    );
  }

  const { uid } = data;
  if (!uid) {
    throw new functions.https.HttpsError("invalid-argument", "UID দিন।");
  }

  await admin.auth().setCustomUserClaims(uid, { admin: true });
  return { message: `${uid} কে Admin claim দেওয়া হয়েছে।` };
});
