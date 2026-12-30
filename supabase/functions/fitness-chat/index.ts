import { makeHandler } from "./handler.ts";

// Keep provider traffic disabled even if an old server setting enables test mode.
// Remove this override only after the owner approves the 100-token pilot.
Deno.serve(makeHandler(
  (name) => name === "FITNESS_CHAT_MODE" ? "off" : Deno.env.get(name),
  fetch,
  // Inject the verified account fingerprint in the private deployment only.
  "", // pilot fingerprint
));
