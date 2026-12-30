function fn() {
  return { baseUrl: karate.properties['baseUrl'] || 'http://localhost:8080/api' };
}
