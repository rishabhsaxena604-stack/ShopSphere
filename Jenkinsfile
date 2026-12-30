pipeline {
  agent any
  options { timestamps(); disableConcurrentBuilds() }
  environment { COMPOSE_PROJECT_NAME = "shopsphere-ci" }
  stages {
    stage('Checkout') { steps { checkout scm } }
    stage('Java tests') { steps { sh 'mvn -B clean verify' } }
    stage('Web build') { steps { dir('frontend') { sh 'npm ci --no-audit && npm run build' } } }
    stage('Integration') { steps {
      sh 'cp .env.example .env && docker compose up -d --build'
      sh 'python3 scripts/smoke.py'
    } }
    stage('Build images') { steps { sh 'docker compose build' } }
  }
  post {
    always {
      junit allowEmptyResults: true, testResults: '**/target/*-reports/*.xml'
      sh 'docker compose down -v || true'
      archiveArtifacts artifacts: 'benchmarks/results/**', allowEmptyArchive: true
    }
  }
}
