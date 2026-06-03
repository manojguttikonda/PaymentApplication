const fs = require('fs');
const path = require('path');

let version = '1.0.0';
try {
  version = fs.readFileSync(path.join(__dirname, '../VERSION'), 'utf8').trim();
} catch (err) {
  console.warn('Could not read VERSION file, defaulting to 1.0.0');
}

const envDir = path.join(__dirname, 'src/environments');
if (!fs.existsSync(envDir)){
    fs.mkdirSync(envDir, { recursive: true });
}

const envConfig = `export const environment = {
  production: false,
  apiUrl: 'http://localhost:8080/api',
  version: '${version}'
};
`;

const envConfigProd = `export const environment = {
  production: true,
  apiUrl: 'http://localhost:8080/api',
  version: '${version}'
};
`;

fs.writeFileSync(path.join(envDir, 'environment.ts'), envConfig);
fs.writeFileSync(path.join(envDir, 'environment.prod.ts'), envConfigProd);
console.log(`Angular environment.ts generated with version ${version}`);
