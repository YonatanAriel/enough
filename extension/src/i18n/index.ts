import type { Language } from "../storage/keys";
import { en } from "./en";
import { he } from "./he";
import type { Messages } from "./messages";

export type { Messages };

export const messagesFor = (language: Language): Messages => (language === "he" ? he : en);
