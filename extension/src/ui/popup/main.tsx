import { render } from "preact";
import { ask } from "../../messages";
import { Popup } from "./Popup";

// Brings the numbers up to this second before they are shown.
void ask("look");
render(<Popup />, document.body);
