# AWS deployment blueprint
This is a deployment configuration, not a provisioned cloud account. Estimate costs and tear down disposable resources. Use a recent supported EKS release and pin your chosen account-specific versions.
1. Provision a VPC across three AZs, private subnets for EKS workloads, RDS PostgreSQL, MSK and ElastiCache. Only the internet-facing ALB resides in public subnets. EKS nodes need outbound access to ECR and AWS APIs (VPC endpoints preferable).
2. Provision RDS PostgreSQL 16 with encryption, backups, TLS, Multi-AZ for production. Create auth, catalog, inventory, cart, "order", payment, notification databases. Use separate database roles scoped to each DB; the local common username is a demo shortcut. Adjust each deployment's DB_USER and Secret accordingly. Grant Flyway migration rights separately where possible.
3. Provision MSK with encryption in transit, private networking, multiple brokers and 3 replicas. Configure Spring Kafka SASL_SSL (IAM or SCRAM), ACLs, topic replication and DLT monitoring. The local topic beans use replication factor 1; provision topics externally and change those values for AWS. Provision ElastiCache Redis with TLS/auth; set Spring Redis TLS/password properties.
4. Create ECR repositories for each app. Authenticate Docker to ECR with short-lived AWS credentials, then build each Dockerfile, tag and push immutable release tags. Build frontend with frontend/ context. Run scanning and deploy by digest.
5. Create EKS cluster, install AWS Load Balancer Controller with IAM role for service account, and issue an ACM certificate. Replace every REPLACE_* value in infra/k8s/application.yaml, and create a namespace and secrets securely. Example shell using environment-supplied values:
   ```sh
   kubectl create namespace shopsphere
   kubectl -n shopsphere create secret generic shop-secrets \
     --from-literal=DB_PASSWORD="$DB_PASSWORD" \
     --from-literal=JWT_SECRET="$JWT_SECRET" \
     --from-literal=INTERNAL_KEY="$INTERNAL_KEY"
   kubectl apply -f infra/k8s/application.yaml
   kubectl -n shopsphere rollout status deployment/order
   ```
   Do not put production passwords in Git or command history; use Secrets Manager and External Secrets operator for actual deployment. The example is for evaluation.
6. Deploy the optional S3 asset bucket with `aws cloudformation deploy --template-file infra/k8s/s3.yaml --stack-name shopsphere-assets --parameter-overrides BucketName=YOUR_UNIQUE_BUCKET`. Use CloudFront OAC with a restricted bucket policy; upload products via the AWS CLI and use CloudFront HTTPS URLs in admin product image fields. The application does not implement direct uploads and the S3_BUCKET variable is informational.
7. Enable ALB access logs, WAF rules, network policies, pod security, autoscaling and Prometheus scraping. The supplied manifest is a baseline; apply service-specific network policy, secret rotation, alerting and resource tuning before public exposure.
8. Jenkins stages build, test, and smoke-test the local stack; add an approved release stage to push to ECR and update EKS using short-lived role credentials. No cloud deployment was executed here.
