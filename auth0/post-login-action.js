/**
 * Auth0 Action (trigger: Post Login).
 * Supabase exige el claim literal `role = authenticated` en el ID token.
 * El access token NO sirve: Auth0 elimina claims no namespaced de access tokens.
 *
 * Pasos: Auth0 Dashboard > Actions > Library > Build Custom > Post Login,
 * pegar este código, Deploy y agregarlo al Login flow.
 */
exports.onExecutePostLogin = async (event, api) => {
  const metadata = event.user.app_metadata || {};
  const rol = metadata.role || metadata.app_role || 'Comprador';

  // Obligatorio para Supabase (RLS).
  api.idToken.setCustomClaim('role', 'authenticated');

  // Claims de la app: se leen en AuthManager.java y en las políticas SQL.
  api.idToken.setCustomClaim('app_role', rol);

  // Opcional, por si luego se usa un cliente con claims namespaced.
  api.idToken.setCustomClaim('https://uyustus.bo/role', rol);
};
