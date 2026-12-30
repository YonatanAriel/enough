import { render } from "preact";
import { BlockedPage } from "./BlockedPage";
import { readTarget } from "./target";

render(<BlockedPage target={readTarget(location.hash)} />, document.body);
