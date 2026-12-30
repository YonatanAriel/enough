export type Language = "he" | "en";

interface Words {
  title: string;
  goesTo: string;
  ownComputer: string;
  /** What stands before and after the app's name. */
  callsItself: [before: string, after: string];
  canRead: string;
  cantChange: string;
  onlyIfYou: string;
  neverFromLink: string;
  ownerKey: string;
  ownerKeyHint: string;
  allow: string;
  cancel: string;
  wrongKey: string;
  tooManyTries: string;
  doneTitle: string;
  done: string;
  goOn: string;
  problemTitle: string;
  problem: string;
}

export const WORDS: Record<Language, Words> = {
  en: {
    title: "Let an app read your screen time?",
    goesTo: "The connection goes to",
    ownComputer: "This is a program on this computer. Any program here could be asking.",
    callsItself: ["It calls itself “", "”. Anyone can pick a name, so go by the address above."],
    canRead: "It can read your time per app and website, unlocks, blocks and rules.",
    cantChange: "It can't change anything or loosen a rule.",
    onlyIfYou: "Continue only if you started this yourself, just now.",
    neverFromLink: "Never continue from a link someone sent you, and never copy the address afterwards.",
    ownerKey: "Owner key",
    ownerKeyHint: "The key you saved when you set up this server",
    allow: "Allow reading",
    cancel: "Cancel",
    wrongKey: "That isn't the owner key. Check it and try again.",
    tooManyTries: "That isn't the owner key, and there were many wrong tries. The right key still works.",
    doneTitle: "Connected",
    done: "Going back to the app.",
    goOn: "Continue",
    problemTitle: "This link doesn't work",
    problem: "The app that sent you here isn't known to this server, so nothing was shared. Start again from the app.",
  },
  he: {
    title: "לאפשר לאפליקציה לקרוא את זמני המסך?",
    goesTo: "החיבור עובר אל",
    ownComputer: "זו תוכנה במחשב הזה. כל תוכנה כאן יכולה לבקש חיבור.",
    callsItself: ["השם שהאפליקציה נתנה לעצמה: ”", "“. כל אחד יכול לבחור שם, לכן מה שקובע הוא הכתובת למעלה."],
    canRead: "תינתן גישת קריאה לזמן בכל אפליקציה ואתר, לפתיחות הטלפון, לחסימות ולכללים.",
    cantChange: "אין אפשרות לשנות דבר, גם לא להקל על חסימה.",
    onlyIfYou: "כדאי להמשיך רק אם הבקשה התחילה ממך, ממש עכשיו.",
    neverFromLink: "אין להמשיך מקישור שמישהו שלח, ואין להעתיק את הכתובת אחר כך.",
    ownerKey: "מפתח הבעלים",
    ownerKeyHint: "המפתח שנשמר בזמן הקמת השרת",
    allow: "אישור קריאה",
    cancel: "ביטול",
    wrongKey: "זה לא מפתח הבעלים. כדאי לבדוק ולנסות שוב.",
    tooManyTries: "זה לא מפתח הבעלים, וכבר היו הרבה ניסיונות שגויים. המפתח הנכון עדיין יעבוד.",
    doneTitle: "החיבור הושלם",
    done: "חוזרים לאפליקציה.",
    goOn: "המשך",
    problemTitle: "הקישור הזה לא עובד",
    problem: "השרת לא מכיר את האפליקציה ששלחה לכאן, ולכן שום דבר לא שותף. אפשר להתחיל מחדש מהאפליקציה.",
  },
};

/** The language chosen on the page, or else the first of the browser's languages. */
export function languageOf(request: Request, params: { get(name: string): string | null | undefined }): Language {
  const wanted = params.get("ui_locales") ?? request.headers.get("Accept-Language") ?? "";
  return /^\s*(he|iw)\b/i.test(wanted) ? "he" : "en";
}
