# React + TypeScript + Vite

## Keycloak setup for Terminko

- Configure the backend's `KEYCLOAK_ISSUER_URI` and `KEYCLOAK_AUDIENCE`. Set the frontend Keycloak variables from `.env.example`. `VITE_KEYCLOAK_AUDIENCE` must match `KEYCLOAK_AUDIENCE`. The Dokploy compose file passes the backend value to the frontend build.
- In the Keycloak realm, open **Clients** and select the frontend client. Open its dedicated client scope under **Client scopes**, then add an **Audience** mapper. Set **Included Client Audience** to the API client ID or **Included Custom Audience** to the configured API audience string. Enable **Add to access token**.
- Assign `admin` or `agent` to each Terminko user as a realm role, or as a client role on the API client whose ID matches `KEYCLOAK_AUDIENCE`. Include the default `roles` client scope on the frontend client and include the assigned application roles in its role scope mappings if **Full scope allowed** is disabled.
- Use **Client scopes → Evaluate** with a test user to verify that the access token includes `KEYCLOAK_AUDIENCE` in `aud` and the intended role in `realm_access.roles` or `resource_access[KEYCLOAK_AUDIENCE].roles`. Verify access with both an administrator and an agent.
- Configure **Valid redirect URIs** for the Terminko frontend origin, its protected paths used after signing in, and `/silent-check-sso.html`. Configure **Web origins** and **Valid post logout redirect URIs** for the same frontend.
- If ElevenLabs calls `POST /api/calls` directly, use a separate confidential Keycloak client with service accounts enabled. Grant its service account the `agent` role and configure the same access-token audience. Supply the client credentials to the server-side integration.

[Keycloak Server Administration Guide](https://www.keycloak.org/docs/latest/server_admin/#_audience)

This template provides a minimal setup to get React working in Vite with HMR and some ESLint rules.

Currently, two official plugins are available:

- [@vitejs/plugin-react](https://github.com/vitejs/vite-plugin-react/blob/main/packages/plugin-react) uses [Oxc](https://oxc.rs)
- [@vitejs/plugin-react-swc](https://github.com/vitejs/vite-plugin-react/blob/main/packages/plugin-react-swc) uses [SWC](https://swc.rs/)

## React Compiler

The React Compiler is not enabled on this template because of its impact on dev & build performances. To add it, see [this documentation](https://react.dev/learn/react-compiler/installation).

## Expanding the ESLint configuration

If you are developing a production application, we recommend updating the configuration to enable type-aware lint rules:

```js
export default defineConfig([
  globalIgnores(['dist']),
  {
    files: ['**/*.{ts,tsx}'],
    extends: [
      // Other configs...

      // Remove tseslint.configs.recommended and replace with this
      tseslint.configs.recommendedTypeChecked,
      // Alternatively, use this for stricter rules
      tseslint.configs.strictTypeChecked,
      // Optionally, add this for stylistic rules
      tseslint.configs.stylisticTypeChecked,

      // Other configs...
    ],
    languageOptions: {
      parserOptions: {
        project: ['./tsconfig.node.json', './tsconfig.app.json'],
        tsconfigRootDir: import.meta.dirname,
      },
      // other options...
    },
  },
])
```

You can also install [eslint-plugin-react-x](https://github.com/Rel1cx/eslint-react/tree/main/packages/plugins/eslint-plugin-react-x) and [eslint-plugin-react-dom](https://github.com/Rel1cx/eslint-react/tree/main/packages/plugins/eslint-plugin-react-dom) for React-specific lint rules:

```js
// eslint.config.js
import reactX from 'eslint-plugin-react-x'
import reactDom from 'eslint-plugin-react-dom'

export default defineConfig([
  globalIgnores(['dist']),
  {
    files: ['**/*.{ts,tsx}'],
    extends: [
      // Other configs...
      // Enable lint rules for React
      reactX.configs['recommended-typescript'],
      // Enable lint rules for React DOM
      reactDom.configs.recommended,
    ],
    languageOptions: {
      parserOptions: {
        project: ['./tsconfig.node.json', './tsconfig.app.json'],
        tsconfigRootDir: import.meta.dirname,
      },
      // other options...
    },
  },
])
```
